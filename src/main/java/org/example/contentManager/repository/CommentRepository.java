package org.example.contentManager.repository;

import org.example.contentManager.entity.Comment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends MongoRepository<Comment, String> {

    List<Comment> findAllByContentIdOrderByCreatedAtAsc(Long contentId);

    List<Comment> findAllByParentCommentId(String parentCommentId);

    void deleteAllByContentId(Long contentId);

    void deleteAllByContentTypeAndContentId(String contentType, Long contentId);
}
