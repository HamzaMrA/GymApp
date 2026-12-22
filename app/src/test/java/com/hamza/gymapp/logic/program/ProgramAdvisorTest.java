package com.hamza.gymapp.logic.program;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.hamza.gymapp.data.entity.Experience;
import com.hamza.gymapp.data.entity.SplitType;
import com.hamza.gymapp.logic.program.ProgramAdvisor.Warning;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Gün/biçim önerileri ve uyarılar: uyarı verir, engellemez. */
public class ProgramAdvisorTest {

    @Test
    public void recommendedSplit_byDays() {
        assertEquals(SplitType.FULL_BODY, ProgramAdvisor.recommendedSplit(3));
        assertEquals(SplitType.UPPER_LOWER, ProgramAdvisor.recommendedSplit(4));
        assertEquals(SplitType.UPPER_LOWER_PPL, ProgramAdvisor.recommendedSplit(5));
        assertEquals(SplitType.PPL, ProgramAdvisor.recommendedSplit(7));
    }

    @Test
    public void recommendedCombination_hasNoWarnings() {
        assertEquals(Collections.emptyList(),
                ProgramAdvisor.warnings(Experience.INTERMEDIATE, 4, SplitType.UPPER_LOWER));
        assertEquals(Collections.emptyList(),
                ProgramAdvisor.warnings(Experience.BEGINNER, 3, SplitType.FULL_BODY));
    }

    @Test
    public void fullBody7Days_warnsNoRestAndTooOften() {
        assertEquals(Arrays.asList(Warning.NO_REST_DAY, Warning.FULL_BODY_TOO_OFTEN),
                ProgramAdvisor.warnings(Experience.ADVANCED, 7, SplitType.FULL_BODY));
    }

    @Test
    public void beginner6Days_warnsAboveRange() {
        assertTrue(ProgramAdvisor.warnings(Experience.BEGINNER, 6, SplitType.PPL)
                .contains(Warning.DAYS_ABOVE_RANGE));
    }

    @Test
    public void ppl3Days_warnsLowFrequency() {
        // Her kas haftada 1 kez
        assertEquals(Collections.singletonList(Warning.LOW_FREQUENCY),
                ProgramAdvisor.warnings(Experience.INTERMEDIATE, 3, SplitType.PPL));
    }

    @Test
    public void oneDay_onlyTooFewDays() {
        assertEquals(Collections.singletonList(Warning.TOO_FEW_DAYS),
                ProgramAdvisor.warnings(Experience.BEGINNER, 1, SplitType.FULL_BODY));
    }
}
