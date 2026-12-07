package com.infotel.seleniumrobot.grid.servlets.server;

import org.eclipse.jetty.server.Connector;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.http.pathmap.PathSpec;
import org.eclipse.jetty.server.handler.PathMappingsHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Expose one web resource stored in src/test/resources on localhost
 * @author behe
 *
 */
public class WebServer {

	private Server server;

    public void startNodeServletServer(int port) throws Exception {
        server = new Server();
        ServerConnector connector = new ServerConnector(server);
        connector.setPort(port);
        server.setConnectors(new Connector[] {connector});
        
        PathMappingsHandler handlers = new PathMappingsHandler();
        server.setHandler(handlers);

        handlers.addMapping(PathSpec.from("/extra/NodeStatusServlet"), new NodeStatusServlet());
        handlers.addMapping(PathSpec.from("/extra/NodeTaskServlet"), new NodeTaskServlet());
        handlers.addMapping(PathSpec.from("/extra/FileServlet/*"), new FileServlet());
        server.start();
    }

    private Map<String, String> getRouterResourceMapping() {

        Map<String, String> mapping = new HashMap<>();
        for (String path: new String[] { "css/bootstrap.min.css",
                                        "css/bootstrap.min.js",
                                        "css/hubCss.css",
                                        "css/iframecss.css",
                                        "css/report.css",
                                        "img/background.jpg",
                                        "img/config.png",
                                        "img/infotel.png",
                                        "img/node.png",
                                        "img/seleniumlogo_low.png",
                                        "img/sessions.png",
                                        "img/up.png",
                                        "js/status.js"
        }) {
            mapping.put("/templates/" + path, "/grid/resources/templates/" + path);
        }

        return mapping;
    }
    
    public void startRouterServletServer(int port) throws Exception {
    	server = new Server();
    	ServerConnector connector = new ServerConnector(server);
    	connector.setPort(port);
    	server.setConnectors(new Connector[] {connector});
    	
    	PathMappingsHandler handlers = new PathMappingsHandler();
    	server.setHandler(handlers);

        for (Map.Entry<String, String> entry: getRouterResourceMapping().entrySet()) {
            handlers.addMapping(PathSpec.from(entry.getValue()), new ResourceServlet(entry.getKey()));
        }
    	
    	handlers.addMapping(PathSpec.from("/grid/admin/GuiServlet"), new GuiServlet());
    	handlers.addMapping(PathSpec.from("/grid/admin/FileServlet/*"), new FileServlet());
    	handlers.addMapping(PathSpec.from("/grid/admin/StatusServlet"), new StatusServlet());
    	server.start();
    }	
	
}
