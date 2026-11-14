package org.example.contentManager.repository;

import org.example.contentManager.entity.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {

    @Modifying
    @Query(value = "INSERT INTO articles (id, title, content, author, published_at) " +
            "VALUES (:id, :title, :content, :author, :publishedAt) " +
            "ON CONFLICT (id) DO UPDATE SET " +
            "title = EXCLUDED.title, content = EXCLUDED.content, author = EXCLUDED.author, published_at = EXCLUDED.published_at",
            nativeQuery = true)
    void upsertWithId(@Param("id") Long id,
                      @Param("title") String title,
                      @Param("content") String content,
                      @Param("author") String author,
                      @Param("publishedAt") Instant publishedAt);
}
