package dk.bpas.wfmarchive.portal.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestRestController {

    @GetMapping(value = "hello/{name}", produces = "text/plain")
    public String doSomething(@PathVariable String name) {
        return name;
    }


}
