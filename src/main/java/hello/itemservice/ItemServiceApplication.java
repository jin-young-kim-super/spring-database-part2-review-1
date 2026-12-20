package hello.itemservice;

import hello.itemservice.config.*;
import hello.itemservice.repository.ItemRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

/**
 * @Import(MemoryConfig.class) : @Configuration이 붙은 메인 설정 클래스 혹은 @SpringBootApplication 위에 보통 붙이며
 * 지정된 MemroryConfig.class 내부의 @Bean 메서드들을 실행시켜 빈을 등록한다.
 *
 * Q. @SpringBootApplication이 있으면 어차피 모든 패키지를 다 돌면서 MemoryConfig도 빈 등록을 할 텐데 왜 @Import를 해줘야 하지?
 * A. 현재 @SpringBootApplication을 보면 web 디렉터리 내부만 자동 스캔하도록 돼 있다.
 * 그래서 config 디렉터리에 있는 MemoryCOnfig.class는 자동 스캔 대상이 아니기 때문이다.
 *
 * @Import의 역할
 * 1. @ComponentScan의 대상 패키지에 포함되지 않은 경우, @Import를 통해 강제로 빈 등록 가능
 * 2. 유연한 설정 변경 : 나중에 MemoryConfig 말고, JDBC 관련 빈을 등록하고 싶을 때에
 * @Import(JDBCCOnfig.class)로 유연하게 빈 등록을 변경할 수가 있다.
 *
 */

@Slf4j
@Import(JdbcTemplateV3Config.class)
@SpringBootApplication(scanBasePackages = "hello.itemservice.web")
public class ItemServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ItemServiceApplication.class, args);
	}

	@Bean
	@Profile("local")
	public TestDataInit testDataInit(ItemRepository itemRepository) {

		return new TestDataInit(itemRepository);
	}

	/**
	 * @SpringBootTest 실행시에만 아래가 동작
	 * -> 스프링 부트는 자동으로 DataSource를 등록하지만, 항상 수동 설정이 우선권을 가지므로
	 * 아래의 dataSource 구현체가 사용이 된다.
	 */
//	@Bean
//	@Profile("test")
//	public DataSource dataSource() {
//		log.info("메모리 데이터베이스 초기화");
//		DriverManagerDataSource dataSource = new DriverManagerDataSource();
//		// DataSource는 h2 Driver(JDBC 구현체)를 사용하겠다고 지정
//		dataSource.setDriverClassName("org.h2.Driver");
//
//		// mem:db -> memory DB(h2 임베디드 모드)
//		dataSource.setUrl("jdbc:h2:mem:db;DB_CLOSE_DELAY=-1");
//		dataSource.setUsername("sa");
//		dataSource.setPassword("");
//		return dataSource;
//	}
}
