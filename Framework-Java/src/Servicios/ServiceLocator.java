package Servicios;
import java.util.HashMap;
import java.util.Map;

public class ServiceLocator {

	// uno solo para toda la app
	//Se inyecta en constructor de controllador- para que se obtengan servicios compartidos 
	
	private Map<String, Object> servicios;

	//recibe el que arma el builder y guarda una copia:
    public ServiceLocator(Map<String, Object> servicios) {
        this.servicios = new HashMap <>(servicios);
    }


    //recive clave de servicio y lo devuelve
    public Object obtener(String nombreServicio) {
    	
    	   Object servicio = servicios.get(nombreServicio);
    	   
    	    //if (servicio == null) {
    	      //  throw new RuntimeException("Servicio no registrado: " + clave);
    	    //}
    	    return servicio;
    	
      
    }
}

