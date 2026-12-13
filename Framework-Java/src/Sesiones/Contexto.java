package Sesiones;

import java.util.HashMap;
import java.util.Map;

public class Contexto {
	private Map <String , Object> contextos;
	
	
	public Contexto() {
		contextos= new HashMap<>();
		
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
//migrar con alexis 

import java.util.HashMap;
import java.util.Map;

public class Contexto {
    public static final String CLAVE_NOMBRE_CLIENTE = "nombreCliente";
    private final Map<String, Object> contextos;

    public Contexto() {
        this.contextos = new HashMap<>();
    }

    public void setAtributo(String clave, Object valor) {
        contextos.put(clave, valor);
    }

    public Object getAtributo(String clave) {
        return contextos.get(clave);
    }

    public int getInt(String clave, int porDefecto) {
        Object val = contextos.get(clave);
        return (val instanceof Integer) ? (Integer) val : porDefecto;
    }

    public String getNombreCliente() {
        Object nombre = contextos.get(CLAVE_NOMBRE_CLIENTE);
        return nombre != null ? nombre.toString() : null;
    }

    public void setNombreCliente(String nombre) {
        contextos.put(CLAVE_NOMBRE_CLIENTE, nombre);
    }

    public void limpiarContexto() {
        contextos.clear();
    }
}
