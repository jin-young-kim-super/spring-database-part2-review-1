package hello.itemservice.repository.jdbctemplate;

import hello.itemservice.domain.Item;
import hello.itemservice.repository.ItemRepository;
import hello.itemservice.repository.ItemSearchCond;
import hello.itemservice.repository.ItemUpdateDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Template 적용
 */

@Slf4j
@Repository
public class JdbcTemplateItemRepositoryV1 implements ItemRepository {

    private final JdbcTemplate template;

    public JdbcTemplateItemRepositoryV1(DataSource dataSource) {
        this.template = new JdbcTemplate(dataSource);
    }

    @Override
    public Item save(Item item) {

        String sql = "insert into item(item_name,price,quantity) values(?,?,?)";

        // KeyHolder : 자동 증가 키(PK) 획득을 위함
        // -> 김영한 왈 , 그냥 자세한 거 몰라도 된다. 그냥 JDBC에서 PK값을 들고 오려면 이렇게 해야 하는 구나 정도만 이해하고 넘어가라고 한다.
        KeyHolder keyHolder = new GeneratedKeyHolder();
        template.update(connection -> {
            // new String[]{"id"} : DB의 자동키 값이 id 컬럼임을 알려줌
            // -> DB INSERT문 실행 후 keyHolder에 id값 반환
            PreparedStatement psmt = connection.prepareStatement(sql, new String[]{"id"});
            psmt.setString(1, item.getItemName());
            psmt.setInt(2,item.getPrice());
            psmt.setInt(3,item.getQuantity());
            return psmt;
        },keyHolder);

        long key = keyHolder.getKey().longValue();
        item.setId(key);
        return item;
    }

    @Override
    public void update(Long itemId, ItemUpdateDto updateParam) {

        String sql = "update item set item_name=?, price=?, quantity=? where id=?";
        template.update(sql,
                updateParam.getItemName(),
                updateParam.getPrice(),
                updateParam.getQuantity(),
                itemId);
    }

    @Override
    public Optional<Item> findById(Long id) {

        String sql = "select id, item_name, price, quantity from item where id = ?";

        try {
            // itemRowMapper() : DB 조회 결과를 Item 객체로 변환
            Item item = template.queryForObject(sql, itemRowMapper(), id);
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

        String sql = "select id, item_name, price, quantity from item";

        // 여기서 부터가 검색 조건에 따른 동적 쿼리 작성 코드임
        // -> JDBC Template이 동적 쿼리가 얼마나 복잡한지 느껴봐라
        if (StringUtils.hasText(itemNameCond) || maxPriceCond != null) {
            sql += " where";
        }
        boolean andFlag = false;
        List<Object> param = new ArrayList<>();
        if (StringUtils.hasText(itemNameCond)) {
            sql += " item_name like concat('%',?,'%')";
            param.add(itemNameCond);
            andFlag = true;
        }
        if (maxPriceCond != null) {
            if (andFlag) {
                sql += " and";
            }
            sql += " price <= ?";
            param.add(maxPriceCond);
        }
        log.info("sql={}", sql);

        List<Item> result = template.query(sql, itemRowMapper());

        return result;
    }

    private RowMapper<Item> itemRowMapper() {
        return ((rs, rowNum) -> {
            Item item = new Item();
            item.setId(rs.getLong("id"));
            item.setItemName(rs.getString("item_name"));
            item.setPrice(rs.getInt("price"));
            item.setQuantity(rs.getInt("quantity"));
            return item;
        });
    }
}
