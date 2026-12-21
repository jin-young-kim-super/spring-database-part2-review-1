package hello.itemservice.repository.mybatis;

import hello.itemservice.domain.Item;
import hello.itemservice.repository.ItemRepository;
import hello.itemservice.repository.ItemSearchCond;
import hello.itemservice.repository.ItemUpdateDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * MyBatis 구현체는 JDBC Template과 마찬가지로, 스프링 예외 변환(DataAccessException)을 자동으로 던진다.
 */


@Slf4j
@Repository
@RequiredArgsConstructor
public class MyBatisItemRepository implements ItemRepository {

    /**
     * mybais-spring 모듈에서 @Mapper가 붙인 ItemMapper 인터페이스와 그와 해당된 XML을 보고,
     * ItemMapper 구현체(정확히는 프록시 객체)을 자동 생성해서 스프링 빈으로 등록을 해준다.
     */
    private final ItemMapper itemMapper;

    @Override
    public Item save(Item item) {
        // ItemMapper의 프록시 객체 출력
        // -> 동적 프록시에 대해서는 스프링 고급편에서 자세히 다룬다.
        log.info("itemMapper class={}",itemMapper.getClass());
        itemMapper.save(item);
        return item;
    }

    @Override
    public void update(Long itemId, ItemUpdateDto updateParam) {
        itemMapper.update(itemId,updateParam);
    }

    @Override
    public Optional<Item> findById(Long id) {
        return itemMapper.findById(id);
    }

    @Override
    public List<Item> findAll(ItemSearchCond cond) {
        return itemMapper.findAll(cond);
    }
}
