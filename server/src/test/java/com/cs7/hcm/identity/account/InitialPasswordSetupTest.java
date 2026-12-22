package com.cs7.hcm.identity.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.shared.SignService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(OutputCaptureExtension.class)
class InitialPasswordSetupTest {

    private final AccountRepository accounts = mock();
    private final SignService signService = mock();
    private final InitialPasswordSetup setup = new InitialPasswordSetup(accounts, signService);

    @BeforeEach
    void setUp() {
        Account master = new Account("master", InitialPasswordSetup.NOT_SET, null, null, null, 1000);
        ReflectionTestUtils.setField(master, "id", 1000);
        given(accounts.findByPasswordHash(InitialPasswordSetup.NOT_SET)).willReturn(List.of(master));
        given(signService.hashPassword(anyString())).willReturn("new-hash");
    }

    @Test
    void replacesTheSeededPasswordAndPrintsIt(CapturedOutput output) {
        given(accounts.replacePasswordHash(eq(1000), eq(InitialPasswordSetup.NOT_SET), eq("new-hash"), any())).willReturn(1);

        setup.afterSingletonsInstantiated();

        ArgumentCaptor<String> password = ArgumentCaptor.captor();
        verify(signService).hashPassword(password.capture());
        assertThat(password.getValue()).hasSize(20);
        assertThat(output).contains("account 'master': " + password.getValue());
    }

    @Test
    void staysQuietWhenAnotherInstanceWasFirst(CapturedOutput output) {
        setup.afterSingletonsInstantiated();

        assertThat(output).doesNotContain("one-time password");
    }
}
