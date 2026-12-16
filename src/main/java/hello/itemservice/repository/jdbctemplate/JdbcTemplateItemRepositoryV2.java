package hello.itemservice.repository.jdbctemplate;

import hello.itemservice.domain.Item;
import hello.itemservice.repository.ItemRepository;
import hello.itemservice.repository.ItemSearchCond;
import hello.itemservice.repository.ItemUpdateDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.BeanPropertySqlParameterSource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 파라미터 바인딩을 위치 지정 방식이 아닌 이름 지정 방식으로 변경
 * -> 위치 지정은 컬럼의 위치 변경, 컬럼의 추가 등에 의해서 버그를 일으키기 십상이다.
 */

/**
 * save,findAll에서는 BeanPropertySqlParameterSource 사용해서 파라미터 지정
 * update에서는 MapSqlParameterSource사용해서 파라미터 지정
 * findById에서는 Map을 사용해서 파라미터 지정
 *
 * -> 어느 걸로 지정해도 상관! 여기서는 여러가지 방법으로 지정가능함을 보여 주기 위해 다양한 방법으로 지정해주고 있는 것일 뿐!
 */

@Slf4j
@Repository
public class JdbcTemplateItemRepositoryV2 implements ItemRepository {

    private final NamedParameterJdbcTemplate template;

    public JdbcTemplateItemRepositoryV2(DataSource dataSource) {

        this.template = new NamedParameterJdbcTemplate(dataSource);
    }

    @Override
    public Item save(Item item) {

        String sql = "insert into item(item_name,price,quantity) " +
                "values(:itemName,:price,:quantity)";

        // item 객체의 필드명으로 파라미터를 자동 생성
        BeanPropertySqlParameterSource param = new BeanPropertySqlParameterSource(item);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        template.update(sql, param, keyHolder);

        long key = keyHolder.getKey().longValue();
        item.setId(key);
        return item;
    }

    @Override
    public void update(Long itemId, ItemUpdateDto updateParam) {

        String sql = "update item" +
                " set item_name=:itemName, price=:price, quantity=:quantity" +
                " where id=:id";
        MapSqlParameterSource param = new MapSqlParameterSource();
        param.addValue("itemName",updateParam.getItemName())
             .addValue("price",updateParam.getPrice())
             .addValue("quantity",updateParam.getQuantity())
                .addValue("id",itemId);

        template.update(sql,param);
    }

    @Override
    public Optional<Item> findById(Long id) {

        String sql = "select id, item_name, price, quantity from item where id = :id";

        try {
            Map<String, Object> param = Map.of("id", id);
            Item item = template.queryForObject(sql, param ,itemRowMapper());
            return Optional.of(item);
        } catch (EmptyResultDataAccessException e) {
            // queryForObject(반환값이 1개일 때 사용) : 만약 조회 결과가 없으면, 예외를 터트린다
            // -> 추상화된 스프링 예외가 EmptyResultDataAccessException이다.
            return Optional.empty();
        }
    }

    /**
     * 동적 쿼리 부분 코드가 너무나도 복잡하고 어렵다.
     * -> 현재 검색 조건이 2개인데, 3,4개로 늘어나면 코드는 훨씬 더 늘어 난다.
     * JDBC Template의 단점 : 동적 쿼리 작성이 어렵다.
     * -> MyBatis는 동적 쿼리 작성에 강하다.
     */
    @Override
    public List<Item> findAll(ItemSearchCond cond) {

        String itemNameCond = cond.getItemName();
        Integer maxPriceCond = cond.getMaxPrice();

        BeanPropertySqlParameterSource param = new BeanPropertySqlParameterSource(cond);

        String sql = "select id, item_name, price, quantity from item";

        // 여기서 부터가 검색 조건에 따른 동적 쿼리 작성 코드임
        // -> JDBC Template이 동적 쿼리가 얼마나 복잡한지 느껴봐라
        if (StringUtils.hasText(itemNameCond) || maxPriceCond != null) {
            sql += " where";
        }
        boolean andFlag = false;

        if (StringUtils.hasText(itemNameCond)) {
            sql += " item_name like concat('%',:itemName,'%')";
            andFlag = true;
        }
        if (maxPriceCond != null) {
            if (andFlag) {
                sql += " and";
            }
            sql += " price <= :maxPrice";
        }
        log.info("sql={}", sql);

        List<Item> result = template.query(sql, param ,itemRowMapper());

        return result;
    }

    /**
     * BeanPropertyRowMapper : ResultSet에 있는 DB 컬럼(스네이크 기법)을 자바 빈 프로퍼티 규약을 기반으로 자동으로 캐멀표기 법으로 변환하여
     * Item 객체에 해당 되는 필드에 매필을 해서 item 객체를 반환
     *
     * Q. 만약에 findALl메서드에서 "select item_name"이 아니라, "select item_nameV1"인 경우에는 어떻게 될까?
     * 이 경우에는 ItemNameV1이라는 필드 명이 없기 때문에 자바 빈 프로퍼티 규약 기반으로 매핑이 안 되지 않나?
     *
     * A. 그렇다! 그래서 JdbcTempalte, Maybatis 같은 곳에서는 별칭 as를 활용하여 select item_nameV1 "as itemName"과 괕이
     * 자바 프로퍼티 규약이 적용될 수 있도록 많이 사용하는 방법이다. 이렇게 되면 setItemName()을 통해 ResultSet의 결과값이 객체 필드에 잘 매핑된다.
     */

    private RowMapper<Item> itemRowMapper() {
        // Item 객체의 필드명을 기반으로 자동으로 snake기법의 컬럼명을 매핑해서 객체로 변환
        // -> 물론 ResultSet에 반환된 칼럼명이다!!!
        return BeanPropertyRowMapper.newInstance(Item.class);
    }
}
