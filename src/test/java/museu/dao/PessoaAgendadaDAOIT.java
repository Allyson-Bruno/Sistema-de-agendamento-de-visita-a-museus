package museu.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;

import org.junit.jupiter.api.Test;

import museu.util.JPAUtil;

class PessoaAgendadaDAOIT {

    @Test
    void deveContarPessoasSomenteNoHorarioEDataDaReserva() {
        EntityManagerFactory factory = JPAUtil.criarFabrica();

        try {
            EntityManager manager = factory.createEntityManager();
            try {
                testarContagemDoGrupo(manager);
            } finally {
                manager.close();
            }
        } finally {
            factory.close();
        }
    }

    private void testarContagemDoGrupo(EntityManager manager) {
        EntityTransaction transacao = manager.getTransaction();
        transacao.begin();

        try {
            Long horarioMunicipal = buscarHorarioDasDez(
                    manager, "Museu Municipal de Barbacena");
            Long horarioLoucura = buscarHorarioDasDez(
                    manager, "Museu da Loucura");

            LocalDate sabado = LocalDate.now()
                    .with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
            LocalDate domingo = sabado.plusDays(1);

            PessoaAgendadaDAO dao = new PessoaAgendadaDAO(manager);

            long municipalSabado = dao.contarPorHorarioEData(horarioMunicipal, sabado);
            long municipalDomingo = dao.contarPorHorarioEData(horarioMunicipal, domingo);
            long loucuraSabado = dao.contarPorHorarioEData(horarioLoucura, sabado);

            inserirGrupoDeTeste(manager, horarioMunicipal, sabado);

            assertEquals(municipalSabado + 3,
                    dao.contarPorHorarioEData(horarioMunicipal, sabado));
            assertEquals(municipalDomingo,
                    dao.contarPorHorarioEData(horarioMunicipal, domingo));
            assertEquals(loucuraSabado,
                    dao.contarPorHorarioEData(horarioLoucura, sabado));
        } finally {
            if (transacao.isActive()) {
                transacao.rollback();
            }
        }
    }

    private Long buscarHorarioDasDez(EntityManager manager, String nomeMuseu) {
        return manager.createQuery("""
                SELECT h.id
                FROM HorarioMuseu h
                WHERE h.museu.nome = :nome
                  AND h.horaInicio = :hora
                """, Long.class)
                .setParameter("nome", nomeMuseu)
                .setParameter("hora", LocalTime.of(10, 0))
                .getSingleResult();
    }

    private void inserirGrupoDeTeste(EntityManager manager, Long horarioId,
                                    LocalDate data) {
        String sql = """
                WITH reserva AS (
                    INSERT INTO agendamento
                        (horario_museu_id, data_visita, email_responsavel,
                         codigo_confirmacao, termo_aceito)
                    VALUES (?1, ?2, 'grupo@example.com', ?3, TRUE)
                    RETURNING id
                )
                INSERT INTO pessoa_agendada
                    (agendamento_id, nome, cpf, tipo_ingresso)
                SELECT reserva.id, pessoa.nome, pessoa.cpf, 'INTEIRO'
                FROM reserva
                CROSS JOIN (VALUES
                    ('Visitante Teste A', '00000000001'),
                    ('Visitante Teste B', '00000000002'),
                    ('Visitante Teste C', '00000000003')
                ) AS pessoa(nome, cpf)
                """;

        manager.createNativeQuery(sql)
                .setParameter(1, horarioId)
                .setParameter(2, data)
                .setParameter(3, UUID.randomUUID())
                .executeUpdate();
    }
}