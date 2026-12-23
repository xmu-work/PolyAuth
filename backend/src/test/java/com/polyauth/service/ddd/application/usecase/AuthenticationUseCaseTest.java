/* 文件说明：自动化测试：验证AuthenticationUseCase相关行为与边界约束。 */

package com.polyauth.service.ddd.application.usecase;

import com.polyauth.service.ddd.application.command.LoginCommand;
import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import com.polyauth.service.ddd.application.port.AccessTokenIssuer;
import com.polyauth.service.ddd.application.port.AccountCrypto;
import com.polyauth.service.ddd.application.port.AuditTrail;
import com.polyauth.service.ddd.application.port.NameCipher;
import com.polyauth.service.ddd.application.port.PasswordVerifier;
import com.polyauth.service.ddd.application.port.TokenSecretHasher;
import com.polyauth.service.ddd.domain.model.AccountStatus;
import com.polyauth.service.ddd.domain.model.UserAccount;
import com.polyauth.service.ddd.domain.repository.TokenSessionRepository;
import com.polyauth.service.ddd.domain.repository.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationUseCaseTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-22T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private UserAccountRepository userRepository;
    @Mock
    private TokenSessionRepository tokenRepository;
    @Mock
    private PasswordVerifier passwordVerifier;
    @Mock
    private NameCipher nameCipher;
    @Mock
    private TokenSecretHasher tokenSecretHasher;
    @Mock
    private AccessTokenIssuer tokenIssuer;
    @Mock
    private AccountCrypto accountCrypto;
    @Mock
    private AuditTrail auditTrail;

    private AuthenticationUseCase useCase;

    /**
     * 初始化每个测试所需的公共对象、夹具和依赖。
     */
    @BeforeEach
    void setUp() {
        useCase = new AuthenticationUseCase(userRepository, tokenRepository, passwordVerifier,
                nameCipher, tokenSecretHasher, tokenIssuer, accountCrypto,
                auditTrail, CLOCK);
    }

    /**
     * 验证“successfulLoginIssuesAndStoresToken”所描述的业务场景。
     */
    @Test
    void successfulLoginIssuesAndStoresToken() {
        UserAccount user = activeUser();
        when(userRepository.findByUserNo("T1008")).thenReturn(Optional.of(user));
        when(passwordVerifier.verify("Pass1234", "hash")).thenReturn(true);
        when(tokenIssuer.issue("T1008", List.of("COURSE")))
                .thenReturn(new AccessTokenIssuer.IssuedToken("jwt-token", 7200));
        when(tokenSecretHasher.hash("jwt-token")).thenReturn("token-hash");
        when(nameCipher.decrypt("cipher")).thenReturn("孙晨");

        var result = useCase.login(new LoginCommand(
                "T1008", "Pass1234", List.of("COURSE"), "127.0.0.1", "request-1"));

        assertThat(result.accessToken()).isEqualTo("jwt-token");
        assertThat(result.displayName()).isEqualTo("孙晨");
        ArgumentCaptor<com.polyauth.service.ddd.domain.model.TokenSession> session =
                ArgumentCaptor.forClass(com.polyauth.service.ddd.domain.model.TokenSession.class);
        verify(tokenRepository).save(session.capture());
        assertThat(session.getValue().tokenHash()).isEqualTo("token-hash");
        assertThat(session.getValue().systemCode()).isEqualTo("COURSE");
        verify(auditTrail).recordLogin(
                any(), anyString(), anyString(), anyBoolean(), any(), anyString(), anyString());
    }

    /**
     * 验证“wrongPasswordUsesSameErrorAsMissingAccount”所描述的业务场景。
     */
    @Test
    void wrongPasswordUsesSameErrorAsMissingAccount() {
        when(userRepository.findByUserNo("T1008")).thenReturn(Optional.of(activeUser()));
        when(passwordVerifier.verify("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> useCase.login(new LoginCommand(
                "T1008", "wrong", List.of("COURSE"), "127.0.0.1", "request-2")))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.UNAUTHENTICATED);
    }

    /**
     * 验证“changePasswordRejectsWeakPassword”所描述的业务场景。
     */
    @Test
    void changePasswordRejectsWeakPassword() {
        assertThatThrownBy(() -> useCase.changePassword(1L, "Admin@123", "12345678"))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.PARAM_INVALID);
        assertThatThrownBy(() -> useCase.changePassword(1L, "Admin@123", "short1"))
                .isInstanceOf(UseCaseException.class)
                .extracting(error -> ((UseCaseException) error).errorCode())
                .isEqualTo(ApplicationErrorCode.PARAM_INVALID);

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).revokeAllForUser(any(), any());
    }

    /**
     * 验证“changePasswordUpdatesHashAndRevokesAllTokens”所描述的业务场景。
     */
    @Test
    void changePasswordUpdatesHashAndRevokesAllTokens() {
        UserAccount user = activeUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordVerifier.verify("Admin@123", "hash")).thenReturn(true);
        when(accountCrypto.hashPassword("NewPass123")).thenReturn("new-hash");

        useCase.changePassword(1L, "Admin@123", "NewPass123");

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().passwordHash()).isEqualTo("new-hash");
        verify(tokenRepository).revokeAllForUser(1L, CLOCK.instant());
    }

    /**
     * 封装与有效用户相关的辅助处理能力。
     */
    private static UserAccount activeUser() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 22, 20, 0);
        return UserAccount.restore(1L, "T1008", "hash", "cipher",
                AccountStatus.NORMAL, false, now, now, 0L);
    }
}
