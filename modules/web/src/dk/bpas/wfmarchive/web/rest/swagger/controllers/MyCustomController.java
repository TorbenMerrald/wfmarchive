package dk.bpas.wfmarchive.web.rest.swagger.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/greeting")
public class MyCustomController {

    @GetMapping(path = "/hello")
    public String sayHello(String name) {
        return "Hello, " + name;
    }
}
