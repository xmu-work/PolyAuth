package com.polyauth.service.ddd.application.usecase;

import com.polyauth.TestFixtures;
import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.service.ddd.application.port.AccountCrypto;
import com.polyauth.service.ddd.application.port.AuditTrail;
import com.polyauth.service.ddd.domain.model.AccountStatus;
import com.polyauth.service.ddd.domain.model.DomainPage;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.repository.OrganizationRepository;
import com.polyauth.service.ddd.domain.repository.RoleGrantRepository;
import com.polyauth.service.ddd.domain.repository.TokenSessionRepository;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * DDD 用户账号用例关键字搜索测试。
 */
class AccountManagementUseCaseTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-22T12:00:00Z"), ZoneOffset.UTC);

    private CryptoComponent crypto;
    private AccountManagementUseCase useCase;

    @BeforeEach
    void setUp() {
        crypto = TestFixtures.crypto();
        LocalDateTime now = LocalDateTime.ofInstant(CLOCK.instant(), ZoneOffset.UTC);
        List<UserAccount> seed = List.of(
                UserAccount.restore(1L, "SG00001", "h", crypto.encrypt("张三"),
                        AccountStatus.NORMAL, false, now, now, 0L),
                UserAccount.restore(150L, "SG00019", "h", crypto.encrypt("李四"),
                        AccountStatus.NORMAL, false, now, now, 0L),
                UserAccount.restore(199L, "0000719", "h", crypto.encrypt("张伟"),
                        AccountStatus.NORMAL, false, now, now, 0L));

        UserAccountRepository userRepository = new InMemoryUserRepository(seed);
        AccountCrypto accountCrypto = new AccountCrypto() {
            @Override
            public String hashPassword(String rawPassword) {
                return crypto.hashPassword(rawPassword);
            }

            @Override
            public String hmac(String secret, String value) {
                return value;
            }

            @Override
            public String encrypt(String plaintext) {
                return crypto.encrypt(plaintext);
            }

            @Override
            public String decrypt(String ciphertext) {
                return crypto.decrypt(ciphertext);
            }

            @Override
            public String hash(String plaintext) {
                return crypto.hash(plaintext);
            }

            @Override
            public String maskName(String realName) {
                return crypto.maskName(realName);
            }

            @Override
            public String maskPhone(String phone) {
                return crypto.maskPhone(phone);
            }
        };

        useCase = new AccountManagementUseCase(
                userRepository,
                mock(OrganizationRepository.class),
                mock(RoleGrantRepository.class),
                mock(TokenSessionRepository.class),
                accountCrypto,
                mock(AuditTrail.class),
                CLOCK);
    }

    /**
     * 验证 DDD 分页查询支持按账号与解密姓名关键字过滤。
     */
    @Test
    @DisplayName("FR-06 DDD 用户列表支持按账号与姓名关键字搜索")
    void pageFiltersByKeywordForUserNoAndRealName() {
        DomainPage<UserAccount> byUserNo = useCase.page(1, 20, null, null, "sg00019");
        assertThat(byUserNo.total()).isEqualTo(1);
        assertThat(byUserNo.items()).extracting(UserAccount::userNo).containsExactly("SG00019");

        DomainPage<UserAccount> byName = useCase.page(1, 20, null, null, "张");
        assertThat(byName.total()).isEqualTo(2);
        assertThat(byName.items()).extracting(UserAccount::userNo)
                .containsExactly("SG00001", "0000719");
    }

    private static final class InMemoryUserRepository implements UserAccountRepository {

        private final List<UserAccount> users;

        private InMemoryUserRepository(List<UserAccount> users) {
            this.users = users;
        }

        @Override
        public Optional<UserAccount> findById(Long userId) {
            return users.stream().filter(u -> u.id().equals(userId)).findFirst();
        }

        @Override
        public Optional<UserAccount> findByUserNo(String userNo) {
            return users.stream().filter(u -> u.userNo().equals(userNo)).findFirst();
        }

        @Override
        public DomainPage<UserAccount> findPage(int page, int pageSize, Long orgId,
                                                String accountStatus) {
            return new DomainPage<>(users.size(), page, pageSize, users);
        }

        @Override
        public List<UserAccount> findByOrgId(Long orgId) {
            return users;
        }

        @Override
        public UserAccount save(UserAccount user) {
            return user;
        }
    }
}
