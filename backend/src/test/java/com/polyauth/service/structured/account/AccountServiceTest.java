/* 文件说明：自动化测试：验证AccountService相关行为与边界约束。 */

package com.polyauth.service.structured.account;

import com.polyauth.service.port.account.SensitiveUserView;
import com.polyauth.service.port.account.UserView;

import com.polyauth.TestFixtures;
import com.polyauth.service.structured.auth.AuthService;
import com.polyauth.service.structured.log.LogService;
import com.polyauth.service.structured.role.RoleService;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.infrastructure.crypto.RelationSignatureService;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamOrg;
import com.polyauth.infrastructure.persistence.structured.repository.IamOrgRepository;
import com.polyauth.infrastructure.persistence.structured.repository.IamUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private IamUserRepository userRepository;
    @Mock
    private AuthService authService;
    @Mock
    private RoleService roleService;
    @Mock
    private IamOrgRepository orgRepository;
    @Mock
    private LogService logService;

    private final CryptoComponent crypto = TestFixtures.crypto();
    private AccountService accountService;

    /**
     * 初始化每个测试所需的公共对象、夹具和依赖。
     */
    @BeforeEach
    void setUp() {
        accountService = new AccountService(
                userRepository, crypto, new RelationSignatureService(crypto),
                authService, roleService, orgRepository, logService);
        ReflectionTestUtils.setField(accountService, "defaultPassword", "Init@123");
    }

    /**
     * 从业务异常中读取稳定的业务错误码。
     */
    private static int code(Throwable e) {
        return ((BusinessException) e).getCode();
    }

    /**
     * 验证“createUserEncryptsSensitiveFieldsAndHashesPassword”所描述的业务场景。
     */
    @Test
    void createUserEncryptsSensitiveFieldsAndHashesPassword() {
        when(userRepository.findByUserNo("zhang")).thenReturn(Optional.empty());
        when(userRepository.save(any(IamUser.class))).thenAnswer(inv -> inv.getArgument(0));

        IamUser user = accountService.createUser("zhang", "Pwd@1", "张三", "13812345678", 1L, "工程师");

        assertThat(user.getAccountStatus()).isEqualTo("NORMAL");
        assertThat(user.getNameEnc()).isNotEqualTo("张三");
        assertThat(crypto.decrypt(user.getNameEnc())).isEqualTo("张三");
        assertThat(user.getPhoneHash()).isEqualTo(crypto.hash("13812345678"));
        assertThat(crypto.verifyPassword("Pwd@1", user.getPasswordHash())).isTrue();
    }

    /**
     * 验证“createUserWithoutPasswordOrPhoneUsesDefaultPassword”所描述的业务场景。
     */
    @Test
    void createUserWithoutPasswordOrPhoneUsesDefaultPassword() {
        when(userRepository.findByUserNo("li")).thenReturn(Optional.empty());
        when(userRepository.save(any(IamUser.class))).thenAnswer(inv -> inv.getArgument(0));

        IamUser user = accountService.createUser("li", null, "李四", null, 1L, null);

        assertThat(crypto.verifyPassword("Init@123", user.getPasswordHash())).isTrue();
        assertThat(user.getPhoneEnc()).isNull();
    }

    /**
     * 验证“createUserRejectsDuplicateUserNo”所描述的业务场景。
     */
    @Test
    void createUserRejectsDuplicateUserNo() {
        when(userRepository.findByUserNo("zhang")).thenReturn(Optional.of(new IamUser()));

        assertThatThrownBy(() -> accountService.createUser("zhang", "p", "张三", null, 1L, null))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.RESOURCE_DUPLICATE.getCode()));
        verify(userRepository, never()).save(any());
    }

    /**
     * 验证“listUsersFiltersByGivenConditionsAndExcludesDeleted”所描述的业务场景。
     */
    @Test
    @SuppressWarnings("unchecked")
    void listUsersFiltersByGivenConditionsAndExcludesDeleted() {
        Page<IamUser> page = new PageImpl<>(List.of());
        when(userRepository.findAll(any(Example.class), any(PageRequest.class))).thenReturn(page);

        assertThat(accountService.listUsers(PageRequest.of(0, 20), 3L, "NORMAL")).isSameAs(page);

        verify(userRepository).findAll(argThat((Example<IamUser> ex) ->
                ex.getProbe().getOrgId() == 3L
                        && "NORMAL".equals(ex.getProbe().getAccountStatus())
                        && ex.getProbe().getIsDeleted() == 0), any(PageRequest.class));
    }

    /**
     * 验证按关键字支持账号与解密姓名模糊搜索并正确分页。
     */
    @Test
    @DisplayName("FR-06 结构化用户列表支持按账号与姓名关键字搜索")
    @SuppressWarnings("unchecked")
    void listUsersFiltersByKeywordMatchingUserNoOrDecryptedRealName() {
        IamUser u1 = TestFixtures.user(1L, "NORMAL", crypto, "p");
        u1.setUserNo("SG00001");
        u1.setNameEnc(crypto.encrypt("张三"));
        IamUser u2 = TestFixtures.user(150L, "NORMAL", crypto, "p");
        u2.setUserNo("SG00019");
        u2.setNameEnc(crypto.encrypt("李四"));
        IamUser u3 = TestFixtures.user(199L, "NORMAL", crypto, "p");
        u3.setUserNo("0000719");
        u3.setNameEnc(crypto.encrypt("张伟"));
        lenient().when(userRepository.findAll(any(Example.class)))
                .thenReturn(List.of(u1, u2, u3));
        lenient().when(userRepository.findAll(any(Example.class), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(u1, u2, u3)));

        Page<IamUser> byUserNo = accountService.listUsers(
                PageRequest.of(0, 20), null, null, "sg00019");
        assertThat(byUserNo.getTotalElements()).isEqualTo(1);
        assertThat(byUserNo.getContent()).extracting(IamUser::getUserNo)
                .containsExactly("SG00019");

        Page<IamUser> byName = accountService.listUsers(
                PageRequest.of(0, 20), null, null, "张");
        assertThat(byName.getTotalElements()).isEqualTo(2);
        assertThat(byName.getContent()).extracting(IamUser::getUserNo)
                .containsExactly("SG00001", "0000719");
    }

    /**
     * 验证“getUserThrowsNotFoundForMissingOrDeleted”所描述的业务场景。
     */
    @Test
    void getUserThrowsNotFoundForMissingOrDeleted() {
        IamUser deleted = TestFixtures.user(2L, "NORMAL", crypto, "p");
        deleted.setIsDeleted(1);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        when(userRepository.findById(2L)).thenReturn(Optional.of(deleted));

        assertThatThrownBy(() -> accountService.getUser(1L))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND.getCode()));
        assertThatThrownBy(() -> accountService.getUser(2L))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND.getCode()));
    }

    /**
     * 验证“sealingRevokesTokensAndRoles”所描述的业务场景。
     */
    @Test
    void sealingRevokesTokensAndRoles() {
        IamUser user = TestFixtures.user(5L, "NORMAL", crypto, "p");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        accountService.changeStatus(5L, "SEALED", "离职");

        assertThat(user.getAccountStatus()).isEqualTo("SEALED");
        assertThat(user.getLeaveTime()).isNotNull();
        verify(authService).revokeUserTokens(5L);
        verify(roleService).revokeAllRoles(5L, null);
    }

    /**
     * 验证“disablingRevokesTokensButKeepsRoles”所描述的业务场景。
     */
    @Test
    void disablingRevokesTokensButKeepsRoles() {
        IamUser user = TestFixtures.user(5L, "NORMAL", crypto, "p");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        accountService.changeStatus(5L, "DISABLED", null);

        verify(authService).revokeUserTokens(5L);
        verifyNoInteractions(roleService);
    }

    /**
     * 验证“enablingDoesNotRevokeAnything”所描述的业务场景。
     */
    @Test
    void enablingDoesNotRevokeAnything() {
        IamUser user = TestFixtures.user(5L, "DISABLED", crypto, "p");
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        accountService.changeStatus(5L, "NORMAL", null);

        assertThat(user.getAccountStatus()).isEqualTo("NORMAL");
        verifyNoInteractions(authService, roleService);
    }

    /**
     * 验证“changeStatusRejectsSealedUserAndUnknownStatus”所描述的业务场景。
     */
    @Test
    void changeStatusRejectsSealedUserAndUnknownStatus() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(TestFixtures.user(5L, "SEALED", crypto, "p")));

        assertThatThrownBy(() -> accountService.changeStatus(5L, "NORMAL", null))
                .satisfies(e -> assertThat(code(e)).isEqualTo(ErrorCode.USER_ALREADY_SEALED.getCode()));
        assertThatThrownBy(() -> accountService.changeStatus(5L, "WHATEVER", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 验证“toViewDecryptsNameAndMasksPhone”所描述的业务场景。
     */
    @Test
    void toViewDecryptsNameAndMasksPhone() {
        IamUser user = TestFixtures.user(5L, "NORMAL", crypto, "p");
        user.setPhoneEnc(crypto.encrypt("13812345678"));

        UserView view = accountService.toView(user);

        assertThat(view.getRealName()).isEqualTo("张*");
        assertThat(view.getPhoneMasked()).isEqualTo("138****5678");
        assertThat(view.getUserNo()).isEqualTo("u5");
    }

    /**
     * 验证独立明文视图只在显式调用时返回完整姓名和电话。
     */
    @Test
    @DisplayName("R49 授权接口返回敏感明文")
    void sensitiveViewReturnsPlainValuesWhenExplicitlyRequested() {
        IamUser user = TestFixtures.user(5L, "NORMAL", crypto, "p");
        user.setPhoneEnc(crypto.encrypt("13812345678"));
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));

        SensitiveUserView view = accountService.getSensitiveView(5L);

        assertThat(view.getRealName()).isEqualTo("张三");
        assertThat(view.getPhone()).isEqualTo("13812345678");
    }

    /**
     * 验证调岗同时更新组织与岗位，不自动删除已有授权。
     */
    @Test
    @DisplayName("R04 员工调岗更新组织与岗位")
    void transferUserUpdatesOrganizationAndPost() {
        IamUser user = TestFixtures.user(5L, "NORMAL", crypto, "p");
        IamOrg org = new IamOrg();
        org.setId(12L);
        org.setStatus("ACTIVE");
        org.setIsDeleted(0);
        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(orgRepository.findById(12L)).thenReturn(Optional.of(org));
        when(userRepository.save(user)).thenReturn(user);

        IamUser updated = accountService.transferUser(5L, 12L, "预算员", 1L);

        assertThat(updated.getOrgId()).isEqualTo(12L);
        assertThat(updated.getPost()).isEqualTo("预算员");
        verify(roleService, never()).revokeAllRoles(anyLong(), anyLong());
        verify(logService).recordPermissionChange(eq(1L), eq(AuthService.ADMIN_SYSTEM_CODE),
                eq("TRANSFER_USER"), eq("user:5"), any(), any(), isNull(), any());
    }
}
