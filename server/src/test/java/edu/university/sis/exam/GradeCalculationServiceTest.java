package edu.university.sis.exam;

import edu.university.sis.exam.service.GradeCalculationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeCalculationServiceTest {

    private final GradeCalculationService service = new GradeCalculationService();

    @Test
    void testGradeBoundaries() {
        assertEquals("A+", service.calculateGrade(95.0).grade());
        assertEquals("A+", service.calculateGrade(85.0).grade());
        assertEquals("A", service.calculateGrade(70.0).grade());
        assertEquals("A-", service.calculateGrade(67.5).grade());
        assertEquals("B+", service.calculateGrade(62.0).grade());
        assertEquals("B", service.calculateGrade(56.0).grade());
        assertEquals("B-", service.calculateGrade(51.0).grade());
        assertEquals("C+", service.calculateGrade(46.0).grade());
        assertEquals("C", service.calculateGrade(40.0).grade());
        assertEquals("D", service.calculateGrade(37.0).grade());
        assertEquals("E", service.calculateGrade(22.0).grade());
    }
}
