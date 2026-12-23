package com.cs7.hcm.iam.permission;

import static org.assertj.core.api.Assertions.assertThat;

import com.cs7.hcm.shared.Scope;
import java.util.List;
import org.junit.jupiter.api.Test;

class GrantTest {

    private static final Grant READ_OWN = new Grant("person:read", Scope.OWN);
    private static final Grant READ_ALL = new Grant("person:read", Scope.ALL);
    private static final Grant WRITE_ALL = new Grant("person:write", Scope.ALL);

    @Test
    void onlyTheFullScopeGivesTheBareAuthority() {
        assertThat(READ_ALL.authority()).isEqualTo("person:read");
        assertThat(READ_OWN.authority()).isEqualTo("person:read:own");
    }

    @Test
    void aWiderScopeCoversANarrowerOneOfTheSamePermission() {
        assertThat(READ_ALL.covers(READ_OWN)).isTrue();
        assertThat(READ_ALL.covers(READ_ALL)).isTrue();
        assertThat(READ_OWN.covers(READ_ALL)).isFalse();
        assertThat(WRITE_ALL.covers(READ_OWN)).isFalse();
    }

    @Test
    void theWidestScopeWins() {
        assertThat(Grant.widest(List.of(READ_OWN, WRITE_ALL, READ_ALL, READ_ALL))).containsExactly(WRITE_ALL, READ_ALL);
        assertThat(Grant.widest(List.of(READ_OWN, READ_OWN))).containsExactly(READ_OWN);
        assertThat(Grant.widest(List.of())).isEmpty();
    }
}
