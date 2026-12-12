package Builder;
import Sesiones.Sesion;
import Interfaces.Comunicador;

import java.util.Map;

import Controladores.Controlador;
import Controladores.ControllerLocator;
import Factory.ControladorFactory;
import Parser.MensajeParser;


public class BuilderSesion {
	
	private Comunicador comunicador ;
	private MensajeParser parser;
	private Map<String, ControladorFactory> factories;

	
	//constr
	
	public BuilderSesion setComunicador(Comunicador comunicador) {
		 this.comunicador = comunicador;
		 return this;
	}

	public BuilderSesion setParser(MensajeParser parser) {
		 this.parser = parser;
		 return this;
	}
	public BuilderSesion setFactories(Map<String, ControladorFactory> factories) {
    this.factories = factories;
    return this;
}
	//La Sesion llama a locator.obtener(mensaje.getRecurso())
public Sesion build() {
	ControllerLocator locator = new ControllerLocator();

	//for con map - usa keyset para devolcer las claves
	//cada recurso se enlaza con la factory
	for (String recurso : factories.keySet()) {
		
		//controlador es abstracta y la factory tiene metodo crear que devuelve 
		//controlador por el supplier 
		//usa factory del recurso de esa vuelta, crea y cada recurso registra su controlador
		 Controlador controlador = factories.get(recurso).crear();
		 //se registra cada recurso
		 locator.registrar(recurso, controlador);
	}
   // locator.registrar("auto", factory.crear());
    return new Sesion(comunicador, locator, parser);
}
}
