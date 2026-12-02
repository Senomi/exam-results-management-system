package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.Course;
import edu.university.sis.exam.entity.Enrollment;
import edu.university.sis.exam.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    Optional<Enrollment> findByStudentAndCourseAndAcademicYearAndSemester(
            User student, Course course, String academicYear, Integer semester);
    List<Enrollment> findByCourseAndAcademicYearAndSemester(
            Course course, String academicYear, Integer semester);
}
