package io.endeavour.stocks.config;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.endeavour.stocks.service.LoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StockCalcAPIConfig {

    LoginService loginService;

    @Autowired
    public StockCalcAPIConfig(LoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * This bean definition adds a Request Interceptor to a StockCalculations Client, that can add Authorization Bearer
     * header parameter to every API call made by the StockCalculation client
     * @return
     */
    @Bean
    public RequestInterceptor generateBearerRequestInterceptor(){
        return requestTemplate -> requestTemplate.header("Authorization", "Bearer "+loginService.getBearerResponseToken());

//        return new RequestInterceptor() {
//            @Override
//            public void apply(RequestTemplate requestTemplate) {
//
//            }
//        }

    }
}
