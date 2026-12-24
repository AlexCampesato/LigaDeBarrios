package Contenedores;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import Modelos.Barrio;
import Repositorios.RepositorioBarrios;

public class ContenedorBarrios implements RepositorioBarrios {

    private final List<Barrio> barrios;

    public ContenedorBarrios() {
        List<Barrio> inicial = new ArrayList<>();
        inicial.add(new Barrio(1, "Almagro", "Comuna 5", "almagro"));
        inicial.add(new Barrio(2, "Belgrano", "Comuna 13", "belgrano"));
        inicial.add(new Barrio(3, "Caballito", "Comuna 6", "caballito"));
        inicial.add(new Barrio(4, "Flores", "Comuna 7", "flores"));
        inicial.add(new Barrio(5, "La Matanza", "Zona Oeste", "la-matanza"));
        inicial.add(new Barrio(6, "Morón", "Zona Oeste", "moron"));
        inicial.add(new Barrio(7, "Palermo", "Comuna 14", "palermo"));
        inicial.add(new Barrio(8, "Recoleta", "Comuna 2", "recoleta"));
        inicial.sort(Comparator.comparing(Barrio::getNombre));
        this.barrios = List.copyOf(inicial);
    }

    @Override
    public List<Barrio> listarTodos() {
        return new ArrayList<>(barrios);
    }

    @Override
    public List<Barrio> buscarPorNombre(String consulta) {
        if (consulta == null || consulta.trim().isEmpty()) {
            return listarTodos();
        }
        String needle = normalizar(consulta);
        List<Barrio> resultado = new ArrayList<>();
        for (Barrio b : barrios) {
            if (normalizar(b.getNombre()).contains(needle) || normalizar(b.getZona()).contains(needle)) {
                resultado.add(b);
            }
        }
        return resultado;
    }

    @Override
    public Barrio buscarPorId(int id) {
        for (Barrio b : barrios) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String nfd = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(Locale.ROOT);
    }
}
