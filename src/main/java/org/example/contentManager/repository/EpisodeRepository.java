package org.example.contentManager.repository;

import org.example.contentManager.entity.Episode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    List<Episode> findAllByPodcastIdOrderByEpisodeNumberAsc(Long podcastId);
}
