package org.example.contentManager.mongo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "comments")
@CompoundIndex(name = "idx_content_type_id", def = "{'contentType': 1, 'contentId': 1}")
public class CommentDocument {

    @Id
    private String id;

    @Indexed
    private String contentType;

    @Indexed
    private Long contentId;

    private String author;

    private String text;

    private String parentCommentId;

    private Instant createdAt;

    private Instant updatedAt;

    @Builder.Default
    private Map<String, Object> metadata = new LinkedHashMap<>();

    @Builder.Default
    private List<CommentDocument> replies = new ArrayList<>();
}
