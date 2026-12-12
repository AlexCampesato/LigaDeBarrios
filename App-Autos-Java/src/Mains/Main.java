package Mains;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Builder.BuilderSesion;
import Comunicadores.ComunicadorConsola;
import Contenedores.ContenedorAutos;
import Controladores.AutoControlador;
import Factory.ControladorFactory;
import Parser.MensajeParser;
import Servicios.ServiceLocator;
import Sesiones.Sesion;

public class Main {

    public static void main(String[] args) {
    	
		//builder services
    	
    	//builder.build; sesion.run();
    	 
         ContenedorAutos contenedor = new ContenedorAutos();
		//ControladorFactory factory = new ControladorFactory(() -> new AutoControlador(contenedor));

        ServiceLocator serviceLocator = new BuilderServiceLocator()
        	        .agregar("autos", new ContenedorAutos())
        	        .build();
         
         
		 //objeto Builderapp que va a guardar el registro de recursos y factories.
   
    	BuilderApp builderApp = new BuilderApp()
    			//"auto" nombre recurso. en mensaje es recurso=auto y clave con la que se guarda la factory en el Map.
    			//() -> new AutoControlador(contenedor): la lambda, que es el Supplier.
    			//Indica cómo crear un AutoControlador,
    			//pero no lo crea en ese momento. contenedor es la variable que creaste en el paso 1.
    			.controlador("auto", () -> new AutoControlador(serviceLocator));
		//.controlador("preguntas", () -> new AutoControlador(contenedor));

         
    	//si hay mas se encadenan aca
    	 Sesion sesionInicial = new BuilderSesion()
        .setComunicador(new ComunicadorConsola())
        .setParser(new MensajeParser())
        .setFactories(builderApp.getFactories())
        .build();
    		
    	 
    	// StringBuilder sb = new StringBuilder();
    	 
    	// sb.append("ho");
    	// sb.append("la");
    	// String s = sb.toString();
    	 //o con factory 
        

       //main -> builder app -> buildersesion, builder locator .... crear sesion factory para crear controladores . 
      //agregar pregunta con factory 
    	 
    	 sesionInicial.run();
    }
}