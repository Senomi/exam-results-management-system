package edu.university.sis.exam.repository;

import edu.university.sis.exam.entity.Course;
import edu.university.sis.exam.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByCourseCodeIgnoreCase(String courseCode);
    List<Course> findByAssignedLecturer(User lecturer);
}
