package com.goods.repo;

import com.goods.entity.PriceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PriceRecordRepository extends JpaRepository<PriceRecord, Long> {
    List<PriceRecord> findByProductIdOrderByPriceDateAsc(Long productId);

    Optional<PriceRecord> findByProductIdAndPriceDate(Long productId, LocalDate priceDate);

    /** 每个商品最新一条价格记录（用于列表展示"当前日期价格"） */
    @org.springframework.data.jpa.repository.Query("select p from PriceRecord p where p.id in " +
            "(select max(r.id) from PriceRecord r group by r.product.id)")
    List<PriceRecord> findLatestOfEachProduct();
}
