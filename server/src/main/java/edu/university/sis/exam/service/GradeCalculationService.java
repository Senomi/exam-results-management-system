package edu.university.sis.exam.service;

import org.springframework.stereotype.Service;

/**
 * Calculates university examination grades and grade points based on approved regulations.
 */
@Service
public class GradeCalculationService {

    public record GradeOutcome(String grade, double gradePoint) {}

    public GradeOutcome calculateGrade(double marks) {
        if (marks >= 85.0 && marks <= 100.0) {
            return new GradeOutcome("A+", 4.0);
        } else if (marks >= 70.0) {
            return new GradeOutcome("A", 4.0);
        } else if (marks >= 65.0) {
            return new GradeOutcome("A-", 3.7);
        } else if (marks >= 60.0) {
            return new GradeOutcome("B+", 3.3);
        } else if (marks >= 55.0) {
            return new GradeOutcome("B", 3.0);
        } else if (marks >= 50.0) {
            return new GradeOutcome("B-", 2.7);
        } else if (marks >= 45.0) {
            return new GradeOutcome("C+", 2.3);
        } else if (marks >= 40.0) {
            return new GradeOutcome("C", 2.0);
        } else if (marks >= 35.0) {
            return new GradeOutcome("D", 1.0);
        } else {
            return new GradeOutcome("E", 0.0);
        }
    }
}
