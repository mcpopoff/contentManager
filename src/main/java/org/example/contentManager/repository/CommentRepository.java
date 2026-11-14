package org.example.contentManager.repository;

import org.example.contentManager.mongo.CommentDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends MongoRepository<CommentDocument, String> {

    List<CommentDocument> findAllByContentTypeAndContentIdOrderByCreatedAtAsc(String contentType, Long contentId);

    List<CommentDocument> findAllByParentCommentId(String parentCommentId);

    void deleteAllByContentTypeAndContentId(String contentType, Long contentId);
}
