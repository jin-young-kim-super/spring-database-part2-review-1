package hello.itemservice.repository.mybatis;

import hello.itemservice.domain.Item;
import hello.itemservice.repository.ItemSearchCond;
import hello.itemservice.repository.ItemUpdateDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

/**
 * Mybatis 매핑 XML을 호출해주는 인터페이스이다(구현체는 자동 등록되며, 추후에 자세히 학습)
 *
 * @Mapper를 붙여줘야 Mybatis에서 인식
 * 실행 순서
 * 1. 인터페이스의 메서드 호출(ex. save)
 * 2. XML의 해당 SQL의 동적 부분을 매핑한 하고 그 SQL문을 실행 후 매핑 정보를 바탕으로 SQL 실행 결과를 객체로 반환
 * -> 이떄 우리가 설정한 snake -> camel 변환 설정을 통해서 SQL 결과를 객체로 매핑한다.
 */

@Mapper
public interface ItemMapper {

    /**
     * @Param의 패키지에 주의!
     * 파라미터가 1개인 경우에는 @Param 생략 가능
     * -> 2개 이상인 경우에는 @Param 필수
     */
    void save(Item item);

    void update(@Param("id") Long id, @Param("updateParam")ItemUpdateDto itemUpdateDto);

    Optional<Item> findById(Long id);

    List<Item> findAll(ItemSearchCond itemSearchCond);
}
