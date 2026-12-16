package hello.itemservice.domain;

import hello.itemservice.repository.ItemRepository;
import hello.itemservice.repository.ItemSearchCond;
import hello.itemservice.repository.ItemUpdateDto;
import hello.itemservice.repository.memory.MemoryItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Commit;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.DefaultTransactionDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @SpringBootTest는 main 패키지의 @SpringBootApplication이 있는 파일을 찾고
 * main의 설정 정보들을 가지고 와서 스프링 빈을 등록한다.
 *
 * 아래 테스트 코드의 문제점
 * -> 이 코드는 예전 MemoryConfig 클래스를 @IMport했을 떄의 테스트 코드이다.
 * 그러나 지금은 JdbcTemplateV3.config를 사용 중인데. 이건 메모리 DB가 아닌 실제 DB이다.
 * 그러다 보니, 우리가 여태껏 서버를 띄우고 화면에서 저장한 데이터들과 아래 테스트 코드를 몇 번 실행한 결과로
 * 여러 데이터들이 DB에 보관된 상태이다.
 * 그러다 보니 @Import를 JdbcTemplateV3Config로 바꾸는 순간 테스트 코드가 정상 동작하지 않는다.
 * -> 우리가 기대하는 테스트는 DB에 데이터가 없는 상태에서 테스트 코드가 돌아 가는 것이다.
 *
 * 정리 : 로컬의 애플리케이션과 테스트가 같은 DB를 사용하고 있는 결과로, 테스트가 우리가 기대하는 대로 동작하지 않는다.
 * -> 해결방법 : 로컬 애플리케이션이 사용하느느 DB와 테스트가 사용하는 DB를 격리/분리 시키는 것이다.
 *
 */

/**
 * @Transactional은 테스트 코드에서는 예외적으로 동작한다.
 * -> 스프링은 @Trasanctional 적용 시, 쿼리문이 성공적으로 실행되면 커밋을 해버린다.
 * 그런데 이전 시간에 테스트 원칙에서 언급했뜻이 각 테스트는 서로 격리돼야 한다. 고로 테스트가 끝나서 커밋이 돼면 안된다.
 * 왜냐하면 테스트 코드의 찌꺼기 데이터가 남기 때문에 다른 테스트에 영향을 끼친다.
 * 그래서 @Transactional은 테스트가 끝나면 커밋이 아니라 롤백이 실행된다.
 *
 * Q. 어? 만약 테스트하려는 메서드에 이미 @Transactional 선언돼 있으며 어떻게 되지? @Transactional이 2개가 되버리잖아?
 * A. 우선 트랜잭션의 시작이 테스트 코드에서 시작하기 때문에, 해당 메서드의 트랜잭션은 테스트 코드의 트랜잭션을 "이어 받아서" 실행된다.
 * (추후에, 트랜잭션 전파 부분에서 자세히 이 부분을 다룰 거기 때문에 대충 이렇게만 알고 있자. 즉 서로 다른 커넥션을 쓰는 것이 아니라
 * 테스트 코드에서 획득한 트랜잭션 커넥션을 이어 받아서 사용)
 *
 */

@Transactional
@SpringBootTest
class ItemRepositoryTest {

    @Autowired
    ItemRepository itemRepository;

    @AfterEach
    void afterEach() {
        //MemoryItemRepository 의 경우 제한적으로 사용
        if (itemRepository instanceof MemoryItemRepository) {
            ((MemoryItemRepository) itemRepository).clearStore();
        }

        // 트랜잭션 롤백
        //transactionManager.rollback(this.status);
    }

    /**
     * 상황에 따라 테스트 종료 시, DB에 데이터가 잘 반영이 됐는 지 눈으로 확인하고 싶을 떄가 있다.
     * 그러나 테스트 코드에서 @Transcational은 테스트 종료 시 모두 자동 롤백이 되기 때문에 불가능하다.
     * 그럴 때에는 @Commit이나 @Rollback(false)를 이용하여, 테스트 종료시 커밋을 하게 만들면 된다.
     */
    //@Transactional
    //@Commit // or @Rollback(false)
    @Test
    void save() {
        //given
        Item item = new Item("itemA", 10000, 10);

        //when
        Item savedItem = itemRepository.save(item);

        //then
        Item findItem = itemRepository.findById(item.getId()).get();
        assertThat(findItem).isEqualTo(savedItem);
    }

    @Test
    void updateItem() {
        //given
        Item item = new Item("item1", 10000, 10);
        Item savedItem = itemRepository.save(item);
        Long itemId = savedItem.getId();

        //when
        ItemUpdateDto updateParam = new ItemUpdateDto("item2", 20000, 30);
        itemRepository.update(itemId, updateParam);

        //then
        Item findItem = itemRepository.findById(itemId).get();
        assertThat(findItem.getItemName()).isEqualTo(updateParam.getItemName());
        assertThat(findItem.getPrice()).isEqualTo(updateParam.getPrice());
        assertThat(findItem.getQuantity()).isEqualTo(updateParam.getQuantity());
    }

    @Test
    void findItems() {
        //given
        Item item1 = new Item("itemA-1", 10000, 10);
        Item item2 = new Item("itemA-2", 20000, 20);
        Item item3 = new Item("itemB-1", 30000, 30);

        itemRepository.save(item1);
        itemRepository.save(item2);
        itemRepository.save(item3);

        //둘 다 없음 검증
        test(null, null, item1, item2, item3);
        test("", null, item1, item2, item3);

        //itemName 검증
        test("itemA", null, item1, item2);
        test("temA", null, item1, item2);
        test("itemB", null, item3);

        //maxPrice 검증
        test(null, 10000, item1);

        //둘 다 있음 검증
        test("itemA", 10000, item1);
    }

    void test(String itemName, Integer maxPrice, Item... items) {
        List<Item> result = itemRepository.findAll(new ItemSearchCond(itemName, maxPrice));
        assertThat(result).containsExactly(items);
    }
}
