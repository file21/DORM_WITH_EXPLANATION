package dorm.dao;

import dorm.model.Announcement;

import java.util.List;

/**
 * AnnouncementRepository
 *
 * Repository interface (DAO contract). Defines persistence operations without tying the app to CSV.
 *
 * <p><b>Layer:</b> DAO.
 */

public interface AnnouncementRepository {
    List<Announcement> findAll();
    void save(Announcement announcement);
    void update(Announcement announcement);
    void delete(Announcement announcement);
}
