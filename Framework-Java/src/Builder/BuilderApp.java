package Builder;

import Controladores.Controlador;
import Factory.ControladorFactory;
import java.util.function.Supplier;
import java.util.HashMap;
import java.util.Map;
import Parser.MensajeParser;
import Framework.AppFramework;

public class BuilderApp {

	//usamos un diccionario de factories para escalar a la posibilidad 
	//de mas controladores, ej controladorAutos , Controlador Cuestionario 
	
	private Map<String, ControladorFactory> factories = new HashMap<>();

	//private ControladorFactory factory;
	// es el default 
// DE ACA SE VA A LA CLASE MAIN Y SE HACE EL IF PARA SABER CUAL ESTA EN TRUE
private boolean consolaDefault = true;
private MensajeParser parser;
private int puerto = 5000;   // valor por defecto

public BuilderApp usarConsola() {
    this.consolaDefault = true;
    return this;
}

public BuilderApp usarSockets() {
    this.consolaDefault = false;
    return this;
}
public BuilderApp setParser(MensajeParser parser) {
    this.parser = parser;
    return this;
}

public BuilderApp setPuerto(int puerto) {
    if (puerto < 1 || puerto > 65535) {
        throw new IllegalArgumentException("Puerto invalido: " + puerto);
    }
    this.puerto = puerto;
    return this;
}


	//recurso obtenido del mensaje parseado- indica quien hace la accion 
	//Supplier para indicar que debera crearse cuando se llame al builderApp 
	
	public BuilderApp controlador(String recurso,Supplier<Controlador> controladorSupplier) {
	//	this.factory = new 	ControladorFactory(controladorSupplier);
		
		
			//if (recurso == null || recurso.isBlank()) {
				//throw new IllegalArgumentException("El recurso no puede estar vacio");
			//}
			//if (controladorSupplier == null) {
				//throw new IllegalArgumentException("Falta el supplier del controlador para: " + recurso);
			//}

			String clave = recurso;
			
			//verifica que la clave no exista 
			if (factories.get(clave) != null) {
				//ver excepcion 
				//throw new IllegalStateException("Ya hay un controlador registrado para: " + clave);
			}
			
			//put segun la clave "elige" el controlador 
			
		//Supplier cuando se llame su metodo .get() se ejecuta y se crea el Supplier
	//---------en "main" 		
//En () -> new AutoControlador(contenedor), 
			//El controlador se crea recién cuando se llama a get().
//el metodo controlador recibira el recurso "auto" y el controladorSuplier

//Crea una factory y le pasa la lambda. La factory la guarda en su atributo.

//luego se llama a a factory.crear(), la factory ejecuta controladorSupplier.get()
			//En ese momento se ejecuta :
//new AutoControlador(contenedor) y se devuelve el controlador nuevo.
			factories.put(clave, new ControladorFactory(controladorSupplier));
			return this;
		}
	//devolver una copia de todas las factories 


	public Map<String, ControladorFactory> getFactories() {
	return Map.copyOf(factories);
}
	//armar todas las factories o armar segun la pedida por session ??
	
	//private Modelo es el mismo 
//private ContenedorAutos cont;
// Crear una instancia del controlador utilizando el Supplier

	// private serian con serviceL Y FACTORY?

	 public AppFramework build() {
    if (parser == null) {
        throw new IllegalStateException("Falta el parser");
    }
    if (factories.isEmpty()) {
        throw new IllegalStateException("Falta registrar al menos un controlador");
    }
    return new AppFramework(Map.copyOf(factories), parser, consolaDefault, puerto);
	 }
}
