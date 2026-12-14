package co.hielosgm.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/**
 * ADR-003: registers every class {@code *UseCase} of {@code co.hielosgm.usecase} as a Spring bean.
 *
 * <p>Use cases carry no Spring stereotype, only {@code @Transactional}; this scan is what turns them
 * into beans, and Spring wraps them in the proxy that opens the transaction.
 */
@Configuration(proxyBeanMethods = false)
@ComponentScan(basePackages = "co.hielosgm.usecase", useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = "^.+UseCase$"))
public class UseCasesConfig {
}
