package com.devotedtex.crm.common;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping({"/login", "/change-password", "/prospects"})
    public String frontend() {
        return "forward:/index.html";
    }
}
