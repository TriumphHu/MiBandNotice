package dev.xiaomiband.wechatrelay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Set;

public final class GroupMatcherTest {
    private final Set<String> targets = GroupMatcher.parseTargets(
            "家人群\n项目组\n家人群\n");

    @Test
    public void parsesTrimmedUniqueTargets() {
        assertEquals(Set.of("家人群", "项目组"), targets);
    }

    @Test
    public void matchesExactTitle() {
        assertEquals("项目组", GroupMatcher.findMatch(
                targets, "项目组", "", "", "小王：已完成"));
    }

    @Test
    public void matchesWechatCountDecorations() {
        assertEquals("项目组", GroupMatcher.findMatch(
                targets, "[3条] 项目组", "", "", "小王：已完成"));
        assertEquals("家人群", GroupMatcher.findMatch(
                targets, "家人群 (4条消息)", "", "", "晚饭见"));
    }

    @Test
    public void matchesSummaryPrefix() {
        assertEquals("项目组", GroupMatcher.findMatch(
                targets, "微信", "", "", "项目组：小王：已完成"));
    }

    @Test
    public void doesNotUseFuzzySubstringMatching() {
        assertNull(GroupMatcher.findMatch(
                targets, "另一个群", "", "", "今晚聊一下项目组的事情"));
    }
}
