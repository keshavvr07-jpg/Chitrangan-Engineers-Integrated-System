package com.fabrication.repository;

import com.fabrication.entity.Testimonial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TestimonialRepository extends JpaRepository<Testimonial, Long> {
    List<Testimonial> findAllByOrderBySortOrderAscIdDesc();
    List<Testimonial> findByPublishedTrueOrderBySortOrderAscIdDesc();
}
