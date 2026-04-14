package com.expertise.ebudget.user.repository;

import com.expertise.ebudget.user.entity.AppNotification;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppNotificationRepository extends JpaRepository<AppNotification, Long> {

    List<AppNotification> findByRecipientUsernameOrderByCreatedAtDesc(String recipientUsername);

    List<AppNotification> findByRecipientUsernameAndReadFalseOrderByCreatedAtDesc(String recipientUsername);

    long countByRecipientUsernameAndReadFalse(String recipientUsername);

    @Modifying
    @Query("UPDATE AppNotification n SET n.read = true WHERE n.id = :id AND n.recipientUsername = :username")
    int markAsRead(@Param("id") Long id, @Param("username") String username);

    @Modifying
    @Query("UPDATE AppNotification n SET n.read = true WHERE n.recipientUsername = :username")
    int markAllAsRead(@Param("username") String username);

    /** Returns the 50 most recent notifications for the given user. */
    default List<AppNotification> findTop50ByRecipientUsername(String username) {
        Pageable pageable = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt"));
        return findByRecipientUsername(username, pageable);
    }

    List<AppNotification> findByRecipientUsername(String recipientUsername, Pageable pageable);
}
