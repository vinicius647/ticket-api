package br.com.vdb.ticket.ticketapi.application.usecase;

import br.com.vdb.ticket.ticketapi.application.port.out.TokenProviderPort;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import br.com.vdb.ticket.ticketapi.domain.model.AuthToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.INVALID_CREDENTIAL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationUseCaseImplTest {

    @Mock
    private TokenProviderPort tokenProvider;

    @Test
    void returnsTheTokenFromTheProvider() {
        when(tokenProvider.getToken("user", "secret")).thenReturn(new AuthToken("access", "refresh", "Bearer", 300L));

        var token = new AuthenticationUseCaseImpl(tokenProvider).getToken("user", "secret");

        assertThat(token.accessToken()).isEqualTo("access");
        assertThat(token.refreshToken()).isEqualTo("refresh");
        assertThat(token.tokenType()).isEqualTo("Bearer");
        assertThat(token.expiresIn()).isEqualTo(300L);
    }

    @Test
    void propagatesProviderFailures() {
        when(tokenProvider.getToken("user", "wrong")).thenThrow(new CredentialException(INVALID_CREDENTIAL));

        assertThatThrownBy(() -> new AuthenticationUseCaseImpl(tokenProvider).getToken("user", "wrong"))
                .isInstanceOf(CredentialException.class)
                .hasMessage(INVALID_CREDENTIAL);
    }

}
