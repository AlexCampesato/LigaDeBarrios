package Comunicadores;

import java.util.Scanner;

import Interfaces.Comunicador;

public class ComunicadorConsola implements Comunicador {

    private final Scanner sc = new Scanner(System.in);

    @Override
    public void Envia(String pregunta) {
        System.out.println(pregunta != null ? pregunta : "");
    }

    @Override
    public String Recibe() {
        if (!sc.hasNextLine()) {
            return null;
        }
        return sc.nextLine();
    }
}
