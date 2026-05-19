package com.daengdong.daengdong.repository;

import com.daengdong.daengdong.entity.DogTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface DogTagRepository extends JpaRepository<DogTag, Long> {
    List<DogTag> findByDogIdOrderByCreatedAtAsc(Long dogId);
    Optional<DogTag> findByIdAndDogId(Long id, Long dogId);
    void deleteByDogId(Long dogId);
    void deleteByDogUserId(Long userId);
}
