package com.lattecosmos.brb.wishes;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WishItemRepository extends JpaRepository<WishItem, Long> {

    List<WishItem> findAllByOrderByCreatedAtDesc();
}
