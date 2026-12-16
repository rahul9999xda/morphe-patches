package app.template.extension.forwarding;

import org.junit.Test;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ForwardingRuleMatcherTest {
    @Test
    public void matchesOnlyRuleAccount() {
        Set<Long> source = new LinkedHashSet<>(Collections.singletonList(100L));
        Set<Long> destination = new LinkedHashSet<>(Collections.singletonList(200L));
        ForwardingRule rule = new ForwardingRule(
                "rule", "Rule", true, 2, source, destination,
                Collections.emptyList(), Collections.emptyList(),
                ForwardingRule.MatchMode.ANY, false, ForwardingRule.DeliveryMode.FORWARD);

        ForwardingMessage matching = new ForwardingMessage(2, 100L, 1, "hello",
                false, false, false);
        ForwardingMessage otherAccount = new ForwardingMessage(3, 100L, 1, "hello",
                false, false, false);

        assertTrue(ForwardingRuleMatcher.matches(rule, matching));
        assertFalse(ForwardingRuleMatcher.matches(rule, otherAccount));
    }
}
