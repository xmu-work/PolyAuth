/* 文件说明：账号业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.account;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.polyauth.service.port.account.AccountUseCase;
import com.polyauth.service.port.account.UserAccountData;

import com.polyauth.service.port.account.SensitiveUserView;
import com.polyauth.service.port.account.UserView;

import com.polyauth.service.structured.auth.AuthService;
import com.polyauth.service.structured.log.LogService;
import com.polyauth.service.structured.role.RoleService;
import com.polyauth.service.common.enums.AccountStatus;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamOrg;
import com.polyauth.infrastructure.persistence.structured.repository.IamOrgRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import com.polyauth.api.shared.RequestIdFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 用户与账号管理应用服务（M02）。
 *
 * <p>账号建立、状态管理（正常/停用/封存/锁定）、批量导入、账号-角色绑定查询。
 * 对应 FR-01～FR-07。
 */
@RequiredArgsConstructor
@Service
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class AccountService implements AccountUseCase {

    private final IamUserRepository userRepository;
    private final CryptoComponent cryptoComponent;
    private final RelationSignatureService signatureService;
    private final AuthService authService;
    private final RoleService roleService;
    private final IamOrgRepository orgRepository;
    private final LogService logService;

    @Value("${iam.default-password:Admin@123}")
    private String defaultPassword;

    /**
     * 创建用户账号。
     *
     * <p>流程：校验账号唯一 → 加密姓名/电话、哈希密码 → 落库。
     * 未指定密码时使用初始密码 iam.default-password。
     */
    @Transactional
    public IamUser createUser(String userNo, String password, String realName, String phone, Long orgId, String post) {
        if (userRepository.findByUserNo(userNo).isPresent()) {
            throw new BusinessException(ErrorCode.RESOURCE_DUPLICATE, "账号已存在: " + userNo);
        }

        LocalDateTime now = LocalDateTime.now();
        IamUser user = new IamUser();
        user.setUserNo(userNo);
        user.setPasswordHash(cryptoComponent.hashPassword(password == null || password.isBlank() ? defaultPassword : password));
        user.setNameEnc(cryptoComponent.encrypt(realName));
        user.setNameHash(cryptoComponent.hash(realName));
        if (phone != null && !phone.isBlank()) {
            user.setPhoneEnc(cryptoComponent.encrypt(phone));
            user.setPhoneHash(cryptoComponent.hash(phone));
        }
        user.setOrgId(orgId);
        user.setPost(post);
        user.setAccountStatus(AccountStatus.NORMAL.getCode());
        user.setIsDeleted(0);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        IamUser saved = userRepository.save(user);
        // 主键由数据库生成，签名必须在拿到 id 之后计算并落库。
        resign(saved);
        return userRepository.save(saved);
    }

    /**
     * 查询用户列表（分页），orgId / accountStatus 为空时不作为条件。
     */
    public Page<IamUser> listUsers(Pageable pageable, Long orgId, String accountStatus) {
        IamUser probe = new IamUser();
        probe.setOrgId(orgId);
        probe.setAccountStatus(accountStatus);
        probe.setIsDeleted(0);
        return userRepository.findAll(Example.of(probe), pageable);
    }

    /**
     * 按组织、状态与账号/姓名关键字分页查询用户。
     */
    @Override
    public Page<IamUser> listUsers(Pageable pageable, Long orgId, String accountStatus, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return listUsers(pageable, orgId, accountStatus);
        }
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        IamUser probe = new IamUser();
        probe.setOrgId(orgId);
        probe.setAccountStatus(accountStatus);
        probe.setIsDeleted(0);
        List<IamUser> matched = userRepository.findAll(Example.of(probe)).stream()
                .filter(user -> matchesKeyword(user, normalized))
                .toList();
        int start = (int) Math.min(pageable.getOffset(), matched.size());
        int end = Math.min(start + pageable.getPageSize(), matched.size());
        return new PageImpl<>(matched.subList(start, end), pageable, matched.size());
    }

    /**
     * 判断用户是否命中账号、解密姓名或主键关键字。
     */
    private boolean matchesKeyword(IamUser user, String normalizedKeyword) {
        if (user.getUserNo() != null
                && user.getUserNo().toLowerCase(Locale.ROOT).contains(normalizedKeyword)) {
            return true;
        }
        if (user.getId() != null && String.valueOf(user.getId()).equals(normalizedKeyword)) {
            return true;
        }
        if (user.getNameEnc() != null) {
            String realName = cryptoComponent.decrypt(user.getNameEnc());
            return realName != null
                    && realName.toLowerCase(Locale.ROOT).contains(normalizedKeyword);
        }
        return false;
    }

    /**
     * 查询用户详情，不存在或已删除时抛出 RESOURCE_NOT_FOUND。
     */
    public IamUser getUser(Long userId) {
        IamUser user = userRepository.findById(userId)
                .filter(u -> u.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在: " + userId));
        verifySignature(user);
        return user;
    }

    /**
     * 变更账号状态（停用/封存/锁定/启用）。
     *
     * <p>流程：校验目标状态 → 更新状态 → 非正常状态吊销全部令牌 → 封存时回收全部角色。
     * 封存（离职）：保留账号、禁用登录、解绑角色与权限，不做物理删除。
     * 对应 FR-05、5.3 离职封存流程。
     */
    @Transactional
    public IamUser changeStatus(Long userId, String targetStatus, String reason) {
        return changeStatus(userId, targetStatus, reason, null);
    }

    /**
     * 修改状态。
     */
    @Transactional
    public IamUser changeStatus(Long userId, String targetStatus, String reason, Long operatorId) {
        AccountStatus target = AccountStatus.fromCode(targetStatus);
        IamUser user = getUser(userId);
        Map<String, Object> before = userSnapshot(user);
        if (AccountStatus.SEALED.getCode().equals(user.getAccountStatus())) {
            throw new BusinessException(ErrorCode.USER_ALREADY_SEALED);
        }

        LocalDateTime now = LocalDateTime.now();
        user.setAccountStatus(target.getCode());
        user.setUpdatedAt(now);
        if (target != AccountStatus.NORMAL) {
            authService.revokeUserTokens(userId);
        }
        if (target == AccountStatus.SEALED) {
            user.setLeaveTime(now);
            roleService.revokeAllRoles(userId, operatorId);
        }
        resign(user);
        IamUser saved = userRepository.save(user);
        logService.recordPermissionChange(operatorId, AuthService.ADMIN_SYSTEM_CODE,
                "CHANGE_USER_STATUS", "user:" + userId,
                before, userSnapshot(saved), null, RequestIdFilter.currentRequestId());
        return saved;
    }

    /**
     * 调整用户组织归属与岗位。
     *
     * <p>调岗保留已有角色，管理员随后按复核结果逐项调整。
     */
    @Transactional
    public IamUser transferUser(Long userId, Long orgId, String post, Long operatorId) {
        IamUser user = getUser(userId);
        if (AccountStatus.SEALED.getCode().equals(user.getAccountStatus())) {
            throw new BusinessException(ErrorCode.USER_ALREADY_SEALED);
        }
        IamOrg org = orgRepository.findById(orgId)
                .filter(item -> item.getIsDeleted() == 0)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND, "组织不存在: " + orgId));
        if (!IamOrg.STATUS_ACTIVE.equals(org.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "停用组织不能接收调岗用户");
        }
        Map<String, Object> before = assignmentSnapshot(user);
        user.setOrgId(orgId);
        user.setPost(post);
        user.setUpdatedAt(LocalDateTime.now());
        user.setUpdatedBy(operatorId);
        resign(user);
        IamUser saved = userRepository.save(user);
        logService.recordPermissionChange(operatorId, AuthService.ADMIN_SYSTEM_CODE,
                "TRANSFER_USER", "user:" + userId,
                before, assignmentSnapshot(saved), null, RequestIdFilter.currentRequestId());
        return saved;
    }

    /**
     * 实体转安全视图：解密姓名、电话脱敏。
     */
    public UserView toView(UserAccountData user) {
        if (user instanceof IamUser managed) {
            verifySignature(managed);
        }
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUserNo(user.getUserNo());
        view.setRealName(cryptoComponent.maskName(cryptoComponent.decrypt(user.getNameEnc())));
        if (user.getPhoneEnc() != null) {
            view.setPhoneMasked(cryptoComponent.maskPhone(cryptoComponent.decrypt(user.getPhoneEnc())));
        }
        view.setOrgId(user.getOrgId());
        view.setPost(user.getPost());
        view.setAccountStatus(user.getAccountStatus());
        view.setLeaveTime(user.getLeaveTime());
        view.setLastLoginAt(user.getLastLoginAt());
        view.setIsDeleted(user.getIsDeleted());
        view.setCreatedAt(user.getCreatedAt());
        view.setUpdatedAt(user.getUpdatedAt());
        return view;
    }

    /**
     * 查询敏感用户明文信息，仅供受独立功能点保护的接口调用。
     */
    public SensitiveUserView getSensitiveView(Long userId) {
        IamUser user = getUser(userId);
        SensitiveUserView view = new SensitiveUserView();
        view.setId(user.getId());
        view.setUserNo(user.getUserNo());
        view.setRealName(cryptoComponent.decrypt(user.getNameEnc()));
        if (user.getPhoneEnc() != null) {
            view.setPhone(cryptoComponent.decrypt(user.getPhoneEnc()));
        }
        return view;
    }

    /**
     * 写入或刷新用户信息 HMAC 签名。
     */
    private void resign(IamUser user) {
        user.setSignature(signatureService.signUser(
                user.getId(), user.getUserNo(), user.getNameEnc(), user.getPhoneEnc(),
                user.getOrgId(), user.getPost(), user.getAccountStatus(),
                user.getIsDeleted() == null ? 0 : user.getIsDeleted()));
    }

    /**
     * 校验用户信息签名，失败即拒绝继续读取敏感字段。
     */
    private void verifySignature(IamUser user) {
        boolean trusted = signatureService.verifyUser(
                user.getSignature(), user.getId(), user.getUserNo(), user.getNameEnc(),
                user.getPhoneEnc(), user.getOrgId(), user.getPost(),
                user.getAccountStatus(),
                user.getIsDeleted() == null ? 0 : user.getIsDeleted());
        if (!trusted) {
            throw new BusinessException(ErrorCode.DATA_TAMPERED,
                    "用户信息签名校验失败，数据可能被篡改: " + user.getId());
        }
    }

    /**
     * 构造账号状态审计快照，不包含姓名、电话、密码或密文。
     */
    private Map<String, Object> userSnapshot(IamUser user) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userId", user.getId());
        snapshot.put("accountStatus", user.getAccountStatus());
        snapshot.put("leaveTime", user.getLeaveTime());
        snapshot.put("orgId", user.getOrgId());
        snapshot.put("post", user.getPost());
        return snapshot;
    }

    /**
     * 构造调岗前后的组织与岗位快照。
     */
    private Map<String, Object> assignmentSnapshot(IamUser user) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("userId", user.getId());
        snapshot.put("orgId", user.getOrgId());
        snapshot.put("post", user.getPost());
        return snapshot;
    }
}
