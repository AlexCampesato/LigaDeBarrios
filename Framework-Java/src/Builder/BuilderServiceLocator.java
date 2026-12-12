package Builder;
import Servicios.ServiceLocator;
import java.util.HashMap;
import java.util.Map;

public class BuilderServiceLocator {

	//se caragan los servicios antes del build()
	private Map<String , Object > servicios = new HashMap <>();
	
	public BuilderServiceLocator agregar(String clave, Object servicio) {
        servicios.put(clave, servicio);
        return this;
    }
	
	public ServiceLocator build() {
	     return new ServiceLocator(servicios);
	 }
}
