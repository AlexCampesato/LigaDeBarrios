package Sesiones;

import java.util.HashMap;
import java.util.Map;

public class Contexto {
	//nombre como const porque lo usa el framework, resto de claves
	//independientes de cada app con dicc comun
    public static  String CLAVE_NOMBRE_CLIENTE = "nombreCliente";

	private Map <String , Object> contextos;
	
	
	public Contexto() {
		contextos= new HashMap<>();
		
	}
	
	//setear nombre 
	public void setNombreCliente(String nombre) {
        contextos.put(CLAVE_NOMBRE_CLIENTE, nombre);
    }
	public String getNombreCliente() {
		Object nombre = contextos.get(CLAVE_NOMBRE_CLIENTE);
	    return nombre != null ? nombre.toString() : null;
	    }

	
	
	public void setAtributo(String clave, Object valor) {
		contextos.put(clave, valor);
		
	}
	//Devuelve valor segun la clave 
	public Object getAtributo(String clave) {
		return contextos.get(clave);
	}
	
	
	public void limpiarContexto() {
		contextos.clear();
	}
}

//Explicar codigo
//public int getInt(String clave, int porDefecto) {
//    Object val = contextos.get(clave);
//    return (val instanceof Integer) ? (Integer) val : porDefecto;
//}

  
    
