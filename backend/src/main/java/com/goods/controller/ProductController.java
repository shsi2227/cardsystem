package com.goods.controller;

import com.goods.entity.PriceRecord;
import com.goods.entity.Product;
import com.goods.repo.PriceRecordRepository;
import com.goods.repo.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
@CrossOrigin
public class ProductController {

    private final ProductRepository productRepo;
    private final PriceRecordRepository priceRepo;

    public ProductController(ProductRepository productRepo, PriceRecordRepository priceRepo) {
        this.productRepo = productRepo;
        this.priceRepo = priceRepo;
    }

    /** 商品列表：支持关键字、品类、瑕疵、排序筛选 */
    @GetMapping
    @PreAuthorize("hasAuthority('product:list')")
    public List<ProductVO> list(@RequestParam(required = false) String keyword,
                                @RequestParam(required = false) String category,
                                @RequestParam(required = false) Boolean hasDefect,
                                @RequestParam(defaultValue = "updatedAt,desc") String sort) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> list = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String kw = "%" + keyword.trim() + "%";
                list.add(cb.or(cb.like(root.get("name"), kw), cb.like(root.get("remark"), kw)));
            }
            if (category != null && !category.isBlank()) {
                list.add(cb.equal(cb.lower(root.get("category")), category.toLowerCase()));
            }
            if (hasDefect != null) {
                list.add(cb.equal(root.get("hasDefect"), hasDefect));
            }
            return cb.and(list.toArray(new Predicate[0]));
        };
        List<Product> products = productRepo.findAll(spec, parseSort(sort));
        Map<Long, PriceRecord> latest = priceRepo.findLatestOfEachProduct().stream()
                .collect(Collectors.toMap(r -> r.getProduct().getId(), r -> r, (a, b) -> a));
        return products.stream().map(p -> ProductVO.of(p, latest.get(p.getId()))).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('product:list')")
    public ProductVO detail(@PathVariable Long id) {
        Product p = productRepo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
        return ProductVO.of(p, priceRepo.findByProductIdAndPriceDate(id, LocalDate.now()).orElse(null));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('product:add')")
    public ProductVO create(@RequestBody Product body) {
        body.setId(null);
        normalize(body);
        Product saved = productRepo.save(body);
        return ProductVO.of(saved, null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('product:edit')")
    public ProductVO update(@PathVariable Long id, @RequestBody Product body) {
        Product p = productRepo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
        p.setName(body.getName());
        p.setCategory(body.getCategory());
        p.setCoverUrl(body.getCoverUrl());
        p.setBuyPrice(body.getBuyPrice());
        p.setSellPrice(body.getSellPrice());
        p.setQuantity(body.getQuantity());
        p.setHasDefect(Boolean.TRUE.equals(body.getHasDefect()));
        p.setDefectDesc(body.getDefectDesc());
        p.setRemark(body.getRemark());
        normalize(p);
        return ProductVO.of(productRepo.save(p), null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('product:delete')")
    public Map<String, Object> delete(@PathVariable Long id) {
        productRepo.deleteById(id);
        return Map.of("success", true);
    }

    /** 品类列表（取已有商品的品类去重） */
    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('product:list')")
    public List<String> categories() {
        return productRepo.findAll().stream()
                .map(Product::getCategory)
                .filter(c -> c != null && !c.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    /** 记录/更新某天的价格（不传日期默认今天，同一天重复提交则覆盖） */
    @PostMapping("/{id}/prices")
    @PreAuthorize("hasAuthority('product:price')")
    public PriceVO recordPrice(@PathVariable Long id, @RequestBody PriceRecord body) {
        Product p = productRepo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
        if (body.getPrice() == null || body.getPrice().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "价格不能为空且不能为负数");
        }
        LocalDate date = body.getPriceDate() == null ? LocalDate.now() : body.getPriceDate();
        PriceRecord record = priceRepo.findByProductIdAndPriceDate(id, date).orElseGet(PriceRecord::new);
        record.setProduct(p);
        record.setPriceDate(date);
        record.setPrice(body.getPrice());
        if (body.getNote() != null) record.setNote(body.getNote());
        return PriceVO.of(priceRepo.save(record));
    }

    @GetMapping("/{id}/prices")
    @PreAuthorize("hasAuthority('product:list')")
    public List<PriceVO> prices(@PathVariable Long id) {
        return priceRepo.findByProductIdOrderByPriceDateAsc(id).stream().map(PriceVO::of).toList();
    }

    @DeleteMapping("/{id}/prices/{recordId}")
    @PreAuthorize("hasAuthority('product:price')")
    public Map<String, Object> deletePrice(@PathVariable Long id, @PathVariable Long recordId) {
        priceRepo.deleteById(recordId);
        return Map.of("success", true);
    }

    private void normalize(Product p) {
        if (p.getName() == null || p.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "商品名称不能为空");
        }
        if (p.getQuantity() == null) p.setQuantity(1);
        if (p.getHasDefect() == null) p.setHasDefect(false);
        if (!p.getHasDefect()) p.setDefectDesc(null);
    }

    private Sort parseSort(String sort) {
        String[] parts = sort.split(",");
        String field = switch (parts[0]) {
            case "buyPrice", "sellPrice", "quantity", "createdAt", "name" -> parts[0];
            default -> "updatedAt";
        };
        return Sort.by(Sort.Direction.fromString(parts.length > 1 ? parts[1] : "desc"), field);
    }

    /* ---------- 返回对象 ---------- */
    public record ProductVO(Long id, String name, String category, String coverUrl,
                           BigDecimal buyPrice, BigDecimal sellPrice, Integer quantity,
                           Boolean hasDefect, String defectDesc, String remark,
                           String createdAt, String updatedAt,
                           BigDecimal latestPrice, String latestPriceDate) {
        static ProductVO of(Product p, PriceRecord latest) {
            DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            return new ProductVO(p.getId(), p.getName(), p.getCategory(), p.getCoverUrl(),
                    p.getBuyPrice(), p.getSellPrice(), p.getQuantity(), p.getHasDefect(),
                    p.getDefectDesc(), p.getRemark(),
                    p.getCreatedAt() == null ? null : p.getCreatedAt().format(f),
                    p.getUpdatedAt() == null ? null : p.getUpdatedAt().format(f),
                    latest == null ? null : latest.getPrice(),
                    latest == null ? null : latest.getPriceDate().toString());
        }
    }

    public record PriceVO(Long id, BigDecimal price, String priceDate, String note) {
        static PriceVO of(PriceRecord r) {
            return new PriceVO(r.getId(), r.getPrice(), r.getPriceDate().toString(), r.getNote());
        }
    }
}
