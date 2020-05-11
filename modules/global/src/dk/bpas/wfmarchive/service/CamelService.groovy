package dk.bpas.wfmarchive.service

import org.apache.camel.CamelContext;

public interface CamelService {
    String NAME = "wfmarchive_CamelService";

    CamelContext camelContext

    def start()
    def stop()
    def suspend()
    def resume()
}