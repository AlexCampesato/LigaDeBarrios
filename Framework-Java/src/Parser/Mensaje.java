package Parser;

public class Mensaje {

	//rama alexis le pone private final 
	
	
	private String recurso;
	private String accion;
	private String[] parametros;

	public Mensaje(String recurso, String accion, String[] parametros) {
		this.recurso = recurso;
		this.accion = accion;
		this.parametros = parametros;
	}

//	 public Mensaje(String recurso, String accion, String[] parametros) {
//	        this.recurso = recurso != null ? recurso.trim().toLowerCase() : "";
//	        this.accion = accion != null ? accion.trim().toLowerCase() : "";
//	        this.parametros = parametros != null ? parametros : new String[0];
//	    }


	public String getRecurso() {
		return recurso;
	}

	
	public String getAccion() {
		return accion;
	}
	
	public String[] getParametros() {
		return parametros;
	}

	
}

