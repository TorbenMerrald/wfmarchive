package dk.bpas.wfmarchive.web.rest.swagger;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.ParameterBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.schema.ModelRef;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Parameter;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

import java.util.ArrayList;
import java.util.List;

@EnableSwagger2
@PropertySource("classpath:/dk/bpas/wfmarchive/web/rest/swagger/swagger.properties")
public class SwaggerConfig {

    @Bean
    public Docket api() {

        ParameterBuilder parameterBuilder = new ParameterBuilder();
        parameterBuilder.name("Authorization")
                .modelRef(new ModelRef("string"))
                .parameterType("header")
                .defaultValue("Bearer <token>")
                .description("Input using: 'Bearer token' - replace <token> with correct token")
                .required(true)
                .build();
        List<Parameter> parameters = new ArrayList<>();
        parameters.add(parameterBuilder.build());

        ParameterBuilder parameterBuilderAccept = new ParameterBuilder();
        parameterBuilderAccept.name("Accept")
                .modelRef(new ModelRef("string"))
                .parameterType("header")
                .defaultValue("application/json")
                .description("JSON or XML representation")
                .required(true)
                .build();

        parameters.add(parameterBuilderAccept.build());

        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(apiInfo())
                .select()
                .apis(RequestHandlerSelectors.basePackage("dk.bpas.wfmarchive"))
                .paths(PathSelectors.any())
                .build()
                .globalOperationParameters(parameters);
    }

    private ApiInfo apiInfo() {
        return new ApiInfoBuilder()
                .title("WFM Archive REST API")
                .description("REST API for communication with WFM Archive.\n\nGeneric documentation can be found here https://files.cuba-platform.com/swagger/7.2/ ")
                .version("1.0.4")
                .build();
    }

}
