package com.goods.config;

import com.goods.entity.PriceRecord;
import com.goods.entity.Product;
import com.goods.repo.PriceRecordRepository;
import com.goods.repo.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/** 首次启动时灌入演示数据 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepo;
    private final PriceRecordRepository priceRepo;

    public DataInitializer(ProductRepository productRepo, PriceRecordRepository priceRepo) {
        this.productRepo = productRepo;
        this.priceRepo = priceRepo;
    }

    @Override
    public void run(String... args) {
        if (productRepo.count() > 0) return;

        Object[][] data = {
                {"iPhone 13 128G 星光色", "手机", new BigDecimal("3200"), new BigDecimal("3650"), 3, false, null, "国行，电池效率89%，配件齐全", "/demo/p1.jpg"},
                {"Air Jordan 1 芝加哥", "球鞋", new BigDecimal("1150"), new BigDecimal("1399"), 1, false, null, "42.5码，2021年发售", "/demo/p2.jpg"},
                {"Sony WH-1000XM4", "耳机", new BigDecimal("980"), new BigDecimal("1180"), 2, true, "耳罩皮有轻微磨损", "降噪旗舰，含收纳包", "/demo/p3.jpg"},
                {"Switch OLED 白色", "游戏机", new BigDecimal("1450"), new BigDecimal("1699"), 1, false, null, "日版，未拆封", "/demo/p4.jpg"},
                {"Kindle Paperwhite 5", "电子书", new BigDecimal("520"), new BigDecimal("650"), 4, false, null, "8G，无压伤", "/demo/p5.jpg"},
                {"Apple Watch S8 41mm", "手表", new BigDecimal("1580"), new BigDecimal("1850"), 2, true, "表壳细微划痕", "GPS版，含两条表带", "/demo/p6.jpg"},
                {"大疆 Mini 3 Pro", "无人机", new BigDecimal("2980"), new BigDecimal("3450"), 1, false, null, "畅飞套装，仅飞过3次", "/demo/p7.jpg"},
                {"乐高 10281 盆景", "积木", new BigDecimal("260"), new BigDecimal("330"), 5, false, null, "全新未拆，可批量", "/demo/p8.jpg"},
                {"戴森 V10 Fluffy", "家电", new BigDecimal("1200"), new BigDecimal("1480"), 1, true, "集尘桶有使用痕迹", "功能正常，含全部吸头", "/demo/p9.jpg"},
                {"罗技 MX Master 3S", "外设", new BigDecimal("380"), new BigDecimal("459"), 6, false, null, "全新，可小刀", "/demo/p10.jpg"}
        };
        Random random = new Random(42);
        for (Object[] row : data) {
            Product p = new Product();
            p.setName((String) row[0]);
            p.setCategory((String) row[1]);
            p.setBuyPrice((BigDecimal) row[2]);
            p.setSellPrice((BigDecimal) row[3]);
            p.setQuantity((Integer) row[4]);
            p.setHasDefect((Boolean) row[5]);
            p.setDefectDesc((String) row[6]);
            p.setRemark((String) row[7]);
            p.setCoverUrl((String) row[8]);
            p = productRepo.save(p);

            // 最近 14 天价格走势
            BigDecimal base = p.getSellPrice();
            for (int i = 13; i >= 0; i--) {
                BigDecimal price = base.subtract(BigDecimal.valueOf(random.nextInt(120)))
                        .setScale(2, java.math.RoundingMode.HALF_UP);
                PriceRecord r = new PriceRecord();
                r.setProduct(p);
                r.setPriceDate(LocalDate.now().minusDays(i));
                r.setPrice(price);
                priceRepo.save(r);
            }
        }
    }
}
