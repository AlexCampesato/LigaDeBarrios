package Builder;

import java.util.Map;

import Controladores.Controlador;
import Controladores.ControllerLocator;
import Factory.ControladorFactory;
import Interfaces.Comunicador;
import Parser.ProtocoloParser;
import Parser.ProtocoloSerializer;
import Parser.TextoRespuestaSerializer;
import Sesiones.Sesion;

public class BuilderSesion {

    private Comunicador comunicador;
    private ProtocoloParser parser;
    private ProtocoloSerializer serializer;
    private Map<String, ControladorFactory> factories;
    private boolean requerirNombreInicial = true;

    public BuilderSesion setComunicador(Comunicador comunicador) {
        if (comunicador == null) {
            throw new IllegalArgumentException("El comunicador no puede ser null.");
        }
        this.comunicador = comunicador;
        return this;
    }

    public BuilderSesion setParser(ProtocoloParser parser) {
        if (parser == null) {
            throw new IllegalArgumentException("El parser no puede ser null.");
        }
        this.parser = parser;
        return this;
    }

    public BuilderSesion setSerializer(ProtocoloSerializer serializer) {
        if (serializer == null) {
            throw new IllegalArgumentException("El serializer no puede ser null.");
        }
        this.serializer = serializer;
        return this;
    }

    public BuilderSesion setFactories(Map<String, ControladorFactory> factories) {
        if (factories == null || factories.isEmpty()) {
            throw new IllegalArgumentException("Debe proveer al menos una factory de controlador.");
        }
        this.factories = factories;
        return this;
    }

    public BuilderSesion setRequerirNombreInicial(boolean requerirNombreInicial) {
        this.requerirNombreInicial = requerirNombreInicial;
        return this;
    }

    public Sesion build() {
        if (comunicador == null) {
            throw new IllegalStateException("Falta configurar el comunicador en BuilderSesion.");
        }
        if (parser == null) {
            throw new IllegalStateException("Falta configurar el parser en BuilderSesion.");
        }
        if (factories == null || factories.isEmpty()) {
            throw new IllegalStateException("Faltan las factories de controladores en BuilderSesion.");
        }

        ProtocoloSerializer serializerEfectivo = (serializer != null)
                ? serializer
                : new TextoRespuestaSerializer();

        ControllerLocator locator = new ControllerLocator();
        for (Map.Entry<String, ControladorFactory> entry : factories.entrySet()) {
            String recurso = entry.getKey();
            ControladorFactory factory = entry.getValue();
            if (factory == null) {
                throw new IllegalStateException("Factory null registrada para el recurso: " + recurso);
            }
            Controlador controlador = factory.crear();
            locator.registrar(recurso, controlador);
        }

        return new Sesion(comunicador, locator, parser, serializerEfectivo, requerirNombreInicial);
    }
}
