package com.example.assignment.repository;

import com.example.assignment.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    //                                                          ↑
    //                                            Long because Comment ID is 1,2,3
}