package hello.itemservice;

import hello.itemservice.domain.Item;
import hello.itemservice.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@Slf4j
@RequiredArgsConstructor
public class TestDataInit {

    private final ItemRepository itemRepository;

    /**
     * 확인용 초기 데이터 추가
     * -> @EventListener(ApplicationReadyEvent.class) : AOP 빈 등 스프링 컨테이너가 모~~든 초기화 작업을 다 끝내고 발생시키는 이벤트
     * Q. @PostConstruct를 사용하면 되지 않나?
     * A. @PostConstruct는 스프링 AOP 관련 빈들이 컨테이너에 등록도기 전에 호출되는 경우가 있다.
     * 그래서 만약에 @Transactional들이 붙어 있는 경우, 제대로 동작하지 않을 수가 있다.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initData() {
        log.info("test data init");
        itemRepository.save(new Item("itemA", 10000, 10));
        itemRepository.save(new Item("itemB", 20000, 20));
    }

}
