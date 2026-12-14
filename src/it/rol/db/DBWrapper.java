/*
 *   Rischi On Line (ROL-RMS), Applicazione web: 
 *   - per la gestione di sondaggi inerenti al rischio corruttivo 
 *   cui i processi organizzativi di una PA possono essere esposti, 
 *   - per la produzione di mappature e reportistica finalizzate 
 *   alla valutazione del rischio corruttivo nella pubblica amministrazione, 
 *   - per ottenere suggerimenti riguardo le misure di mitigazione 
 *   che possono calmierare specifici rischi 
 *   - e per effettuare il monitoraggio al fine di verificare quali misure
 *   proposte sono state effettivamente attuate dai soggetti interessati
 *   alla gestione dei processi a rischio e stabilire quantitativamente 
 *   in che grado questa attuazione di misure abbia effettivamente ridotto 
 *   i livelli di rischio.
 *
 *   Risk Mapping and Management Software (ROL-RMS),
 *   web application: 
 *   - to assess the amount and type of corruption risk to which each organizational process is exposed, 
 *   - to publish and manage, reports and information on risk
 *   - and to propose mitigation measures specifically aimed at reducing risk, 
 *   - also allowing monitoring to be carried out to see 
 *   which proposed mitigation measures were then actually implemented 
 *   and quantify how much that implementation of measures actually 
 *   reduced risk levels.
 *   
 *   Copyright (C) 2022-2026 Giovanroberto Torre
 *   all right reserved
 *
 *   This program is free software; you can redistribute it and/or modify
 *   it under the terms of the GNU General Public License as published by
 *   the Free Software Foundation; either version 2 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU General Public License for more details.
 *
 *   You should have received a copy of the GNU General Public License
 *   along with this program; if not, write to the Free Software
 *   Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA 02111-1307 USA<br>
 *
 *   Giovanroberto Torre <gianroberto.torre@gmail.com>
 *   Universita' degli Studi di Verona
 *   Via Dell'Artigliere, 8
 *   37129 Verona (Italy)
 */

package it.rol.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import it.rol.ConfigManager;
import it.rol.DBManager;
import it.rol.bean.ActivityBean;
import it.rol.bean.BeanUtil;
import it.rol.bean.CodeBean;
import it.rol.bean.DepartmentBean;
import it.rol.bean.FileDocBean;
import it.rol.bean.IndicatorBean;
import it.rol.bean.InterviewBean;
import it.rol.bean.ItemBean;
import it.rol.bean.MeasureBean;
import it.rol.bean.MeasurementBean;
import it.rol.bean.PersonBean;
import it.rol.bean.ProcessBean;
import it.rol.bean.QuestionBean;
import it.rol.bean.RiskBean;
import it.rol.db.QueryImpl;
import it.rol.exception.AttributoNonValorizzatoException;
import it.rol.exception.CommandException;
import it.rol.exception.WebStorageException;
import it.rol.util.Utils;


/**
 * <p><code>DBWrapper.java</code> &egrave; la classe che:<ul> 
 * <li>implementa l'accesso al database utilizzato dall'applicazione
 * <code>Risk Mapping Software (ROL-RMS)</code> nonch&eacute;</li>
 * <li>l'esecuzione delle query di selezione e la gestione dei risultati 
 * restituiti, che impacchetta in oggetti di tipo JavaBean e 
 * restituisce al chiamante.</li>
 * <li>Gestisce anche l'esecuzione delle query di scrittura (inserimento,
 * aggiornamento, eliminazione) che effettua su valori ricevuti in input
 * in strutture di tipo Map-Dictionary.</li></ul></p>
 *
 * @author <a href="mailto:gianroberto.torre@gmail.com">Giovanroberto Torre</a>
 */
public class DBWrapper extends QueryImpl {

    /**
     * <p>La serializzazione necessita di dichiarare una costante di tipo long
     * identificativa della versione seriale.<br />
     * (Se questo dato non fosse inserito, verrebbe calcolato in maniera
     * automatica dalla JVM, e questo potrebbe portare a errori
     * riguardo alla serializzazione).</p>
     * <p><small>I moderni IDE, come Eclipse, permettono di assegnare
     * questa costante in due modi diversi:
     *  <ul>
     *  <li>o attraverso un valore di default assegnato a questa costante<br />
     *  (p.es. <code>private static final long serialVersionUID = 1L;</code>)
     *  </li>
     *  <li>o attraverso un valore calcolato tramite un algoritmo implementato
     *  internamente<br /> (p.es.
     *  <code>private static final long serialVersionUID = -8762739881448133461L;</code>)
     *  </li></small></p>
     */
    private static final long serialVersionUID = -8762739881448133461L;
    /**
     * <p>Logger della classe per scrivere i messaggi di errore.
     * All logging goes through this logger.</p>
     * <p>Non &egrave; privata ma Default (friendly) per essere visibile
     * negli oggetti ovverride implementati da questa classe.</p>
     */
    protected static Logger LOG = Logger.getLogger(DBWrapper.class.getName());
    /**
     * <p>Nome di questa classe
     * (viene utilizzato per contestualizzare i messaggi di errore).</p>
     * <p>Non &egrave; privata ma Default (friendly) per essere visibile
     * negli oggetti ovverride implementati da questa classe.</p>
     */
    static final String FOR_NAME = "\n" + Logger.getLogger(new Throwable().getStackTrace()[0].getClassName()) + ": ";
    /**
     * <p>Connessione db postgres di pol.</p>
     */
    protected static DataSource rol_manager = null;
    /**
     * <p>Recupera da Servlet la stringa opportuna per il puntamento del DataSource.</p>
     */
    private static String contextDbName = DBManager.getDbName();


    /**
     * <p>Costruttore. Prepara le connessioni.</p>
     * <p>Viene usata l'interfaccia
     * <a href="https://docs.oracle.com/javase/7/docs/api/javax/sql/DataSource.html">DataSource</a>
     * per ottenere le connessioni.</p>
     * <p>Usa il pattern Singleton per evitare di aprire connessioni inutili
     * in caso di connessioni gi&agrave; aperte.</p>
     *
     * @throws WebStorageException in caso di mancata connessione al database per errore password o dbms down
     * @see DataSource
     */
    public DBWrapper() throws WebStorageException {
        if (rol_manager == null) {
            try {
                rol_manager = (DataSource) ((Context) new InitialContext()).lookup(contextDbName);
                if (rol_manager == null)
                    throw new WebStorageException(FOR_NAME + "La risorsa " + contextDbName + "non e\' disponibile. Verificare configurazione e collegamenti.\n");
            } catch (NamingException ne) {
                throw new WebStorageException(FOR_NAME + "Problema nel recuperare la risorsa jdbc/rol per problemi di naming: " + ne.getMessage());
            } catch (Exception e) {
                throw new WebStorageException(FOR_NAME + "Errore generico nel costruttore: " + e.getMessage(), e);
            }
        }
    }


    /* ********************************************************** *
     *                     Metodi di SELEZIONE                    *
     * ********************************************************** */
    
    /**
     * <p>Seleziona i dati della rilevazione.</p>
     * <p>A seconda del valore dei parameri ricevuti, assume i seguenti comportamenti:
     * <dl><dt>se viene passato l'id rilevazione sul primo e secondo parametro</dt>
     * <dd>restituisce i dati della specifica rilevazione, avente tale valore
     * come identificativo,</dd>
     * <dt>se viene passato un valore qualunque sul primo parametro e -1 sul secondo parametro</dt>
     * <dd>restituisce i dati dell'ultima rilevazione che ha trovato,
     * in base all'ordine di data_rilevazione</dd></dl></p>
     * <p>Ritorna un CodeBean rappresentante la rilevazione desiderata, oppure quella che si
     * trova in testa alla lista di rilevazioni ordinate per data rilevazione discendente.</p>
     *
     * @param idSurvey  intero rappresentante l'identificativo dell rilevazione desiderato (oppure un valore qualunque se non si cerca una specifica rilevazione)
     * @param getAll    intero rappresentante il valore convenzionale -1 se si desidera ottenere l'ultima rilevazione (o un valore qualunque se si cerca una specifica rilevazione)
     * @return <code>CodeBean</code> - CodeBean rappresentante la rilevazione rispondente ai criteri di selezione
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public CodeBean getSurvey(int idSurvey,
                              int getAll)
                       throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        CodeBean survey = null;
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(GET_SURVEY);
            pst.clearParameters();
            pst.setInt(1, idSurvey);
            pst.setInt(2, getAll);
            rs = pst.executeQuery();
            if (rs.next()) {
                survey = new CodeBean();
                BeanUtil.populate(survey, rs);
            }
            // Tries (just tries) to engage the Garbage Collector
            pst = null;
            // Get out
            return survey;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto CodeBean non valorizzato; problema nella query dell\'ultima rilevazione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (ClassCastException cce) {
            String msg = FOR_NAME + "Problema in una conversione di tipi nella query dell\'ultima rilevazione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + cce.getMessage(), cce);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Seleziona i dati di una o pi&uacute; rilevazioni.</p>
     * <p>A seconda del valore dei parameri ricevuti, assume i seguenti comportamenti:
     * <dl><dt>se viene passato l'id rilevazione sul primo e secondo parametro</dt>
     * <dd>restituisce una struttura vettoriale contenente un oggetto valorizzato con
     * i dati della specifica rilevazione, avente tale valore come identificativo,</dd>
     * <dt>se viene passato un valore qualunque sul primo parametro e -1 sul secondo parametro</dt>
     * <dd>restituisce una struttura vettoriale contenente un oggetto valorizzato per
     * ogni rilevazione che ha trovato, in base all'ordine specificato nella query</dd></dl></p>
     * <p>Ritorna un ArrayList di CodeBean rappresentante la rilevazione desiderata,
     * oppure tutte le rilevazioni trovate, ordinate per ordine specificato nella query.</p>
     *
     * @param idSurvey  intero rappresentante l'identificativo dell rilevazione desiderato (oppure un valore qualunque se non si cerca una specifica rilevazione)
     * @param getAll    intero rappresentante il valore convenzionale -1 se si desidera ottenere l'ultima rilevazione (o un valore qualunque se si cerca una specifica rilevazione)
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - ArrayList di CodeBean rappresentante la/le rilevazione/i rispondente/i ai criteri di selezione
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public ArrayList<CodeBean> getSurveys(int idSurvey,
                                          int getAll)
                                   throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        CodeBean survey = null;
        ArrayList<CodeBean> surveys = new ArrayList<>();
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(GET_SURVEY);
            pst.clearParameters();
            pst.setInt(1, idSurvey);
            pst.setInt(2, getAll);
            rs = pst.executeQuery();
            while (rs.next()) {
                survey = new CodeBean();
                BeanUtil.populate(survey, rs);
                surveys.add(survey);
            }
            // Tries (just tries) to engage the Garbage Collector
            pst = null;
            // Let's go away
            return surveys;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Struttura di CodeBean non valorizzata; problema nella query dell\'ultima rilevazione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (ClassCastException cce) {
            String msg = FOR_NAME + "Problema in una conversione di tipi nella query delle rilevazioni.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + cce.getMessage(), cce);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }
    
    
    /**
     * <p>Seleziona la lista delle aree di rischio collegate alla
     * rilevazione passata come parametro, corredate di macroprocessi
     * ad esse aggregati.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione rispetto a cui si vogliono recuperare le strutture
     * @return <code>ArrayList&lt;ProcessBean&gt;</code> - ArrayList rappresentante l'elenco delle aree di rischio trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ProcessBean> getAree(PersonBean user,
                                       CodeBean survey)
                                throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1 = null;
            int nextParam = NOTHING;
            ProcessBean area = null;
            ArrayList<ProcessBean> aree = new ArrayList<>();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_AREE_BY_SURVEY);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    area = new ProcessBean();
                    ArrayList<ProcessBean> mats = new ArrayList<>();
                    BeanUtil.populate(area, rs);
                    // Per ogni area di rischio recupera i suoi macroprocessi
                    pst = null;
                    nextParam = NOTHING;
                    pst = con.prepareStatement(GET_MACRO_AT_BY_AREA);
                    pst.clearParameters();
                    pst.setInt(++nextParam, area.getId());
                    pst.setInt(++nextParam, survey.getId());    // pleonastica
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        ProcessBean mat = new ProcessBean();
                        BeanUtil.populate(mat, rs1);
                        mats.add(mat);
                    }
                    area.setProcessi(mats);
                    aree.add(area);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return aree;
             } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di un bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);               
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Struttura di CodeBean non valorizzata; problema nella query delle aree di rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Data una rilevazione, restituisce la lista gerarchica delle strutture
     * rilevate.</p>
     * <p>Calcola il numero totale di nodi subordinati in base al seguente
     * algoritmo:<dl>
     * <dt>strutture di IV livello</dt>
     * <dd>0</dd>
     * <dt>strutture di III livello</dt>
     * <dd>num.nodi subordinati = num.figli diretti</dd>
     * <dt>strutture di II livello</dt>
     * <dd>num.nodi subordinati = num.figli diretti + num.figli di figli </dd>
     * <dt>strutture di I livello</dt>
     * <dd>num.nodi subordinati = num.figli diretti + num.figli II livello + num.figli III livello</dd>
     * </dl></p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione rispetto a cui si vogliono recuperare le strutture
     * @return <code>ArrayList&lt;DepartmentBean&gt;</code> - ArrayList di strutture coinvolte nel contesto della rilevazione
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "null" })
    public ArrayList<DepartmentBean> getStructures(PersonBean user,
                                                   CodeBean survey)
                                            throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs, rs1, rs2, rs3 = null;
        DepartmentBean s1, s2, s3, s4 = null;
        AbstractList<DepartmentBean> structs = new ArrayList<>();
        Vector<DepartmentBean> vS2 = null;
        Vector<DepartmentBean> vS3 = null;
        Vector<DepartmentBean> vS4 = null;
        int totalChildren = NOTHING;
        int idThru = NOTHING;   // id globale
        try {
            // TODO: Controllare se user è superuser
            // Chiama il metodo che costruisce la query
            StringBuffer query = new StringBuffer(getQueryStructures(survey.getId(), NOTHING, NOTHING, NOTHING, DEFAULT_ID));
            con = rol_manager.getConnection();
            pst = con.prepareStatement(String.valueOf(query));
            pst.clearParameters();
            rs = pst.executeQuery();
            while (rs.next()) {
                // Incrementa l'id globale
                ++idThru;
                // Crea una struttura di I livello vuota
                s1 = new DepartmentBean();
                // Crea un contenitore di informazioni aggiuntive
                ItemBean infoS1 = new ItemBean();
                // Valorizza la struttura di I livello col contenuto della query
                BeanUtil.populate(s1, rs);
                // Vi memorizza l'id globale
                infoS1.setCodice(String.valueOf(idThru + DOT + s1.getId() + DASH + s1.getLivello()));
                // Ne imposta il livello
                s1.setLivello((byte) 1);
                // Prepara il recupero dei figli di livello 2
                pst = null;
                // Crea una struttura per i figli
                vS2 = new Vector<>();
                // Prepara la query
                query = new StringBuffer(getQueryStructures(survey.getId(), NOTHING, NOTHING, NOTHING, s1.getId()));
                // Recupera le strutture figlie
                pst = con.prepareStatement(String.valueOf(query));
                pst.clearParameters();
                rs1 = pst.executeQuery();
                while (rs1.next()) {
                    // Incrementa l'id globale
                    ++idThru;
                    // Crea una struttura di II livello vuota
                    s2 = new DepartmentBean();
                    // Crea un contenitore di informazioni aggiuntive
                    ItemBean infoS2 = new ItemBean();
                    // Valorizza la struttura di II livello tramite la query
                    BeanUtil.populate(s2, rs1);
                    // Vi memorizza l'id globale
                    infoS2.setCodice(String.valueOf(idThru + DOT + s2.getId() + DASH + s2.getLivello()));
                    // Ne imposta il livello
                    s2.setLivello((byte) 2);
                    // Ne imposta il padre
                    s2.setPadre(s1);
                    // Ne recupera i figli di livello 3 (nipoti)
                    pst = null;
                    vS3 = new Vector<>();
                    query = new StringBuffer(getQueryStructures(survey.getId(), NOTHING, NOTHING, s2.getId(), NOTHING));
                    pst = con.prepareStatement(String.valueOf(query));
                    pst.clearParameters();
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Incrementa l'id globale
                        ++idThru;
                        // Crea una struttura di III livello vuota
                        s3 = new DepartmentBean();
                        // Crea un contenitore di informazioni aggiuntive
                        ItemBean infoS3 = new ItemBean();
                        // Valorizza la struttura di III livello tramite la query
                        BeanUtil.populate(s3, rs2);
                        // Vi memorizza l'id globale
                        infoS3.setCodice(String.valueOf(idThru + DOT + s3.getId() + DASH + s3.getLivello()));
                        // Ne imposta il livello
                        s3.setLivello((byte) 3);
                        // Ne imposta il padre
                        s3.setPadre(s2);
                        // Ne recupera i figli di livello 4 (pronipoti)
                        pst = null;
                        vS4 = new Vector<>();
                        query = new StringBuffer(getQueryStructures(survey.getId(), NOTHING, s3.getId(), NOTHING, NOTHING));
                        pst = con.prepareStatement(String.valueOf(query));
                        pst.clearParameters();
                        rs3 = pst.executeQuery();
                        while (rs3.next()) {
                            // Incrementa l'id globale
                            ++idThru;
                            // Crea una struttura di IV livello vuota
                            s4 = new DepartmentBean();
                            // Crea un contenitore di informazioni aggiuntive
                            ItemBean infoS4 = new ItemBean();
                            // Valorizza la struttura di IV livello tramite query
                            BeanUtil.populate(s4, rs3);
                            // Ne imposta il livello
                            s4.setLivello((byte) 4);
                            // Ne imposta il padre
                            s4.setPadre(s3);
                            // Memorizza l'id globale nel contenitore informativo
                            infoS4.setCodice(String.valueOf(idThru + DOT + s4.getId() + DASH + s4.getLivello()));
                            // Valorizza il numero di subordinati
                            infoS4.setExtraInfo(String.valueOf(NOTHING));
                            // Salva le informazioni aggiuntive
                            s4.setExtraInfo(infoS4);
                            // La aggiunge alla lista dei IV livello
                            vS4.add(s4);
                        }
                        // Aggiunge i IV livelli alla struttura di III livello
                        s3.setFiglie(vS4);
                        // Inizializza il numero totale di subordinati
                        totalChildren = vS4.size();
                        // Valorizza il numero di subordinati
                        infoS3.setExtraInfo(String.valueOf(totalChildren));
                        // Salva le informazioni aggiuntive
                        s3.setExtraInfo(infoS3);
                        // Aggiunge il III livello alla lista dei III livello
                        vS3.add(s3);
                    }
                    // Aggiunge i III livelli alla struttura di II livello
                    s2.setFiglie(vS3);
                    // Incrementa il numero totale di subordinati
                    totalChildren = totalChildren + vS3.size();
                    // Valorizza il numero totale di subordinati
                    infoS2.setExtraInfo(String.valueOf(totalChildren));
                    // Salva le informazioni aggiuntive
                    s2.setExtraInfo(infoS2);
                    // Aggiunge il II livello alla lista dei II livello
                    vS2.add(s2);
                }
                // Aggiunge i II livelli alla struttura di I livello
                s1.setFiglie(vS2);
                // Incrementa il numero totale di subordinati
                totalChildren = totalChildren + vS2.size();
                // Memorizza il numero totale di subordinati
                infoS1.setExtraInfo(String.valueOf(totalChildren));
                // Salva le informazioni aggiuntive
                s1.setExtraInfo(infoS1);
                // Aggiunge il I livello all'elenco dei I livello
                structs.add(s1);
            }
            // Tries (just tries) to engage the Garbage Collector
            pst = null;
            // Get out
            return (ArrayList<DepartmentBean>) structs;
        } catch (AttributoNonValorizzatoException anve) {
            String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di un bean.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + anve.getMessage(), anve);
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto DepartmentBean non valorizzato; problema nella query delle strutture in rilevazione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Data una rilevazione e una struttura di primo livello, restituisce
     * i suoi nodi subordinati.</p>
     * <p><strong>NOTE:</strong></p><dl>
     * <dt>Scomparsa del blocco finally:</dt> 
     * <dd>Connection, PreparedStatement e ResultSet implementano tutti 
     * l'interfaccia AutoCloseable. Java garantisce la loro chiusura sicura 
     * al termine del blocco try, anche in caso di eccezioni.</dd>
     * <dt>Rimozione di @SuppressWarnings({ "null" }):</dt>
     * <dd>Non avendo più variabili inizializzate a null fuori dal blocco 
     * (come con = null), il compilatore non genererà più falsi allarmi 
     * sui potenziali puntatori nulli.</dd>
     * <dt>Rimozione del NullPointerException fittizio:</dt> 
     * <dd>Nel finally veniva catturata una NullPointerException nel caso in cui 
     * la connessione fosse fallita in partenza. Con il try-with-resources, 
     * se rol_manager.getConnection() fallisce o restituisce errore, 
     * il blocco non viene nemmeno avviato e le risorse successive 
     * non vengono allocate, eliminando alla radice il problema.</dd>
     * <dt>Ottimizzazione delle stringhe:</dt> 
     * <dd>Rimosso l'uso ridondante di StringBuffer e String.valueOf(query). 
     * La stringa SQL viene estratta direttamente in una variabile String queryStr.</dd>
     * <dt>Javadoc corretto:</dt> 
     * <dd>Rimossi i tag HTML malformati ed aggiunto il parametro 
     * s1 mancante, per evitare da parte del plugin Maven 
     * errori in fase di build.</dd></dl>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param s1        oggetto della struttura di primo livello
     * @param survey    oggetto contenente i dati della rilevazione rispetto a cui si vogliono recuperare le strutture
     * @return <code>Vector&lt;DepartmentBean&gt;</code> - Vector di strutture di livello 2 figlie di s1 (livello 1)
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public Vector<DepartmentBean> getStructuresByStructure(PersonBean user,
                                                           DepartmentBean s1,
                                                           CodeBean survey)
                                                    throws WebStorageException {
        // TODO: Controllare se user è superuser
        Vector<DepartmentBean> vS2 = new Vector<>();
        try {
            String queryStr = getQueryStructures(survey.getId(), NOTHING, NOTHING, NOTHING, s1.getId());
            // Le risorse vengono aperte e gestite automaticamente in ordine di dichiarazione
            try (Connection con = rol_manager.getConnection();
                 PreparedStatement pst = con.prepareStatement(queryStr);
                 ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {               
                    // Crea una struttura di II livello vuota
                    DepartmentBean s2 = new DepartmentBean();
                    // Valorizza la struttura di II livello tramite la query
                    BeanUtil.populate(s2, rs);
                    // Ne imposta il livello
                    s2.setLivello((byte) 2);
                    // Ne imposta il padre
                    s2.setPadre(s1);
                    // Aggiunge il II livello all'elenco dei II livello
                    vS2.add(s2);
                }
                s1.setFiglie(vS2);
                return vS2;
            }
        } catch (AttributoNonValorizzatoException anve) {
            String msg = FOR_NAME + "Si e' verificato un problema nell'accesso ad un attributo obbligatorio di un bean.\n";
            LOG.severe(msg + anve.getMessage());
            throw new WebStorageException(msg + anve.getMessage(), anve);
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto DepartmentBean non valorizzato; problema nella query delle strutture.\n";
            LOG.severe(msg + sqle.getMessage());
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }

    
    /**
     * <p>Dato un id e un livello, restituisce una struttura selezionata 
     * in base a quell'id nella tabella identificata in base al livello.</p>
     *
     * @param user          oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param id            identificativo della struttura che si vuol recuperare
     * @param level         identificativo dell'insieme in cui ricercare la struttura
     * @param codeSurvey    riservato
     * @return <code>DepartmentBean</code> - la struttura cercata
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public DepartmentBean getStructure(PersonBean user,
                                       int id,
                                       byte level,
                                       String codeSurvey)
                                throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            DepartmentBean uo = null;
            // TODO: Controllare se user è superuser
            try {
                String query = getQueryStructure(id, level);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea una struttura vuota
                    uo = new DepartmentBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(uo, rs);
                }
                // Tries (just tries) to engage the Garbage Collector
                pst = null;
                // Let's go away
                return uo;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query della struttura in base all'id.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }

    
    /**
     * <p>Dato il suo id, restituisce un soggetto contingente (ente esterno,
     * o soggetto interessato).</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idSubject identificativo del soggetto contingente cercato
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>DepartmentBean</code> - il soggetto contingente cercato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public DepartmentBean getSubject(PersonBean user,
                                     int idSubject,
                                     CodeBean survey)
                                     throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean rawSubj = null;
            DepartmentBean subject = null;
            Vector<DepartmentBean> structBySubj = null;
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_SUBJECT);
                pst.clearParameters();
                pst.setInt(++nextParam, idSubject);
                pst.setInt(++nextParam, idSubject);
                pst.setBoolean(++nextParam, GET_ALL);
                pst.setBoolean(++nextParam, GET_ALL);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    rawSubj = new ItemBean();
                    // Crea una struttura vuota
                    subject = new DepartmentBean();
                    // Valorizza l'oggetto grezzo col contenuto della query
                    BeanUtil.populate(rawSubj, rs);
                    // Prepara le strutture collegate
                    structBySubj = new Vector<>();
                    // Vi aggiunge le strutture trovate
                    if (rawSubj.getCod1() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod1(), ELEMENT_LEV_1, survey.getNome()));
                    }
                    if (rawSubj.getCod2() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod2(), ELEMENT_LEV_2, survey.getNome()));
                    }
                    if (rawSubj.getCod3() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod3(), ELEMENT_LEV_3, survey.getNome()));
                    }
                    if (rawSubj.getCod4() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod4(), ELEMENT_LEV_4, survey.getNome()));
                    }
                    // Travasa gli altri estremi, precedentemente estratti
                    subject.setId(rawSubj.getId());
                    subject.setNome(rawSubj.getNome());
                    subject.setInformativa(rawSubj.getInformativa());
                    subject.setOrdinale(rawSubj.getOrdinale());
                    // TODO: è possibile recuperare qui il tipo inserendolo in extraInfo
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return subject;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query del soggetto contingente.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    

    /**
     * <p>Dato un identificativo di un'attivit&agrave;, restituisce una lista 
     * di soggetti contingenti (enti esterni o soggetti interessati) collegati
     * ad essa.</p>
     *
     * @param user          oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idActivity    identificativo dell'attivita' cui il soggetto contingente e' collegato
     * @param survey        oggetto contenente i dati della rilevazione
     * @return <code>Vector&lt;DepartmentBean&gt;</code> - elenco di soggetti contingenti cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public Vector<DepartmentBean> getSubjects(PersonBean user,
                                              int idActivity,
                                              CodeBean survey)
                                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean rawSubj = null;
            DepartmentBean subject = null;
            Vector<DepartmentBean> subjects = new Vector<>();
            Vector<DepartmentBean> structBySubj = null;
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_SUBJECT_BY_ACTIVITY);
                pst.clearParameters();
                pst.setInt(++nextParam, idActivity);                
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    rawSubj = new ItemBean();
                    // Crea una struttura vuota
                    subject = new DepartmentBean();
                    // Valorizza l'oggetto grezzo col contenuto della query
                    BeanUtil.populate(rawSubj, rs);
                    // Prepara le strutture collegate
                    structBySubj = new Vector<>();
                    // Vi aggiunge le strutture trovate
                    if (rawSubj.getCod1() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod1(), ELEMENT_LEV_1, survey.getNome()));
                    }
                    if (rawSubj.getCod2() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod2(), ELEMENT_LEV_2, survey.getNome()));
                    }
                    if (rawSubj.getCod3() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod3(), ELEMENT_LEV_3, survey.getNome()));
                    }
                    if (rawSubj.getCod4() != BEAN_DEFAULT_ID) {
                        structBySubj.add(getStructure(user, rawSubj.getCod4(), ELEMENT_LEV_4, survey.getNome()));
                    }
                    // Travasa gli altri estremi, precedentemente estratti
                    subject.setId(rawSubj.getId());
                    subject.setNome(rawSubj.getNome());
                    subject.setInformativa(rawSubj.getInformativa());
                    subject.setOrdinale(rawSubj.getOrdinale());
                    // TODO: è possibile recuperare qui il tipo inserendolo in extraInfo
                    // TODO: valorizzare le strutture che coadiuvano il soggetto
                    subjects.add(subject);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return subjects;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query del soggetto contingente.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Dato in input un elenco vettoriale di macroprocessi censiti 
     * dall'anticorruzione, contenenti al proprio interno i rispettivi 
     * processi figli, estrae un elenco di strutture collegate 
     * a ciascun processo figlio e lo inserisce in una mappa (Dictionary)
     * in cui le chiavi sono costituite dagli identificativi dei processi
     * figli e i valori dalle strutture rispettivamente collegate 
     * ai processi stessi. Le strutture vengono recuperate in base
     * al collegamento con le fasi in cui sono articolati i processi.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param mats      elenco contenente tutti i macroprocessi - e relativi processi figli - privi di strutture collegate
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>HashMap&lt;Integer, ArrayList&lt;DepartmentBean&gt;&gt;</code> - la tabella contenente le strutture indicizzate per identificativo di processo
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public HashMap<Integer, ArrayList<DepartmentBean>> getStructures(PersonBean user,
                                                                     final ArrayList<ProcessBean> mats,
                                                                     CodeBean survey)
                                                              throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            ItemBean rawStructure = null;
            ArrayList<DepartmentBean> depts = null;
            HashMap<Integer, ArrayList<DepartmentBean>> structsByPat = new HashMap<>();
            // TODO: Controllare se user è superuser
            try {
                // Per ogni macroprocesso
                for (ProcessBean mat : mats) {
                    // Recupera i suoi processi
                    for (ProcessBean pat : mat.getProcessi()) {
                        // (Ri)Crea una lista vuota di strutture
                        depts = new ArrayList<>();
                        // Recupera le strutture associate al processo corrente tramite le sue eventuali fasi
                        int nextParam = NOTHING;
                        pst = con.prepareStatement(GET_STRUCTS_BY_PROCESS_AT);
                        pst.clearParameters();
                        pst.setInt(++nextParam, pat.getId());                
                        pst.setInt(++nextParam, survey.getId());
                        rs = pst.executeQuery();
                        while (rs.next()) {
                            // Crea un oggetto per la struttura grezza
                            rawStructure = new ItemBean();
                            // Valorizza la struttura grezza col contenuto della query
                            BeanUtil.populate(rawStructure, rs);
                            // I rami sono alternativi perché c'è un solo id struttura per ogni tupla
                            if (rawStructure.getCod4() > NOTHING) {
                                depts.add(getStructure(user, rawStructure.getCod4(), ELEMENT_LEV_4, survey.getNome()));
                            }
                            else if (rawStructure.getCod3() > NOTHING) {
                                depts.add(getStructure(user, rawStructure.getCod3(), ELEMENT_LEV_3, survey.getNome()));
                            }      
                            else if (rawStructure.getCod2() > NOTHING) {
                                depts.add(getStructure(user, rawStructure.getCod2(), ELEMENT_LEV_2, survey.getNome()));
                            }                            
                            else if (rawStructure.getCod1() > NOTHING) {
                                depts.add(getStructure(user, rawStructure.getCod1(), ELEMENT_LEV_1, survey.getNome()));
                            }
                        }
                        // Setta nella mappa la lista di strutture appena calcolata
                        structsByPat.put(new Integer(pat.getId()), depts);
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return structsByPat;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query delle strutture in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Dato in input un elenco vettoriale di macroprocessi censiti 
     * dall'anticorruzione, contenenti al proprio interno i rispettivi 
     * processi figli, estrae un elenco di soggetti contingenti collegati 
     * a ciascun processo figlio e lo inserisce in una mappa (Dictionary)
     * in cui le chiavi sono costituite dagli identificativi dei processi
     * figli e i valori dai soggetti rispettivamente collegati 
     * ai processi stessi. Le strutture vengono recuperate in base
     * al collegamento con le fasi in cui sono articolati i processi.</p>
     * <p>I soggetti contingenti vengono anche detti &quot;soggetti terzi&quot;
     * o &quot;soggetti interessati&quot;.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param mats      elenco contenente tutti i macroprocessi - e relativi processi figli - privi di soggetti contingenti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>HashMap&lt;Integer, ArrayList&lt;DepartmentBean&gt;&gt;</code> - la tabella contenente i soggetti indicizzati per identificativo di processo
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public HashMap<Integer, ArrayList<DepartmentBean>> getSubjects(PersonBean user,
                                                                   final ArrayList<ProcessBean> mats,
                                                                   CodeBean survey)
                                                            throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            ItemBean rawSubject = null;
            DepartmentBean subject = null;
            ArrayList<DepartmentBean> subjects = null;
            Vector<DepartmentBean> supports = null;
            HashMap<Integer, ArrayList<DepartmentBean>> subjectsAsMap = new HashMap<>();
            // TODO: Controllare se user è superuser
            try {
                // Per ogni macroprocesso
                for (ProcessBean mat : mats) {
                    // Recupera i suoi processi
                    for (ProcessBean pat : mat.getProcessi()) {
                        // Crea una lista vuota di soggetti contingenti
                        subjects = new ArrayList<>();
                        // Crea una lista vuota di strutture di supporto
                        supports = new Vector<>();
                        // Recupera i soggetti associati al processo corrente tramite le sue eventuali fasi
                        int nextParam = NOTHING;
                        pst = con.prepareStatement(GET_SUBJECTS_BY_PROCESS_AT);
                        pst.clearParameters();
                        pst.setInt(++nextParam, pat.getId());                
                        pst.setInt(++nextParam, survey.getId());
                        rs = pst.executeQuery();
                        while (rs.next()) {
                            // Crea un oggetto per il soggetto grezzo
                            rawSubject = new ItemBean();
                            // Crea un oggetto per il soggetto "raffinato"
                            subject = new DepartmentBean();
                            // Valorizza la struttura grezza col contenuto della query
                            BeanUtil.populate(rawSubject, rs);
                            // I rami sono alternativi perché c'è, al più, un solo id struttura (di supporto) per ogni tupla
                            if (rawSubject.getCod4() > NOTHING) {
                                supports.add(getStructure(user, rawSubject.getCod4(), ELEMENT_LEV_4, survey.getNome()));
                            }
                            else if (rawSubject.getCod3() > NOTHING) {
                                supports.add(getStructure(user, rawSubject.getCod3(), ELEMENT_LEV_3, survey.getNome()));
                            }      
                            else if (rawSubject.getCod2() > NOTHING) {
                                supports.add(getStructure(user, rawSubject.getCod2(), ELEMENT_LEV_2, survey.getNome()));
                            }                            
                            else if (rawSubject.getCod1() > NOTHING) {
                                supports.add(getStructure(user, rawSubject.getCod1(), ELEMENT_LEV_1, survey.getNome()));
                            }
                            // Travasa gli estremi del soggetto grezzo negli attributi del soggetto raffinato
                            subject.setId(rawSubject.getId());
                            subject.setNome(rawSubject.getNome());
                            subject.setInformativa(rawSubject.getInformativa());
                            subject.setOrdinale(rawSubject.getOrdinale());
                            subject.setFiglie(supports);
                            subjects.add(subject);
                        }
                        // Setta nella mappa la lista di strutture appena calcolata
                        subjectsAsMap.put(new Integer(pat.getId()), subjects);
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return subjectsAsMap;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query dei soggetti contingenti in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Estrae un elenco di tutti i soggetti contingenti trovati 
     * nella rilevazione corrente:<ul>
     * <li>filtrandoli in base al loro essere master (se true) o slave (se false) 
     * se il III parametro (getAll) &egrave; <i>false</i>, <b>oppure</b></li>
     * <li>indipendentemente dal loro essere master/slave
     * se il III parametro &egrave; <i>true</i>.</li></ul>
     * Esempi:<dl>
     * <dt><pre>getSubjects(user, true, false, survey)</pre></dt>
     * <dd>restituisce solo i soggetti contingenti flaggati come master</dd>
     * <dt><pre>getSubjects(user, false, false, survey)</pre></dt>
     * <dd>restituisce solo i soggetti contingenti flaggati come slave</dd>
     * <dt><pre>getSubjects(user, ?, true, survey)</pre></dt>
     * <dd>restituisce tutti i soggetti contingenti indipendentemente da come sono flaggati
     * (indipendentemente dal valore del II parametro)</dd>
     * </p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param master    boolean specificante se il soggetto cercato e' master o slave
     * @param getAll    boolean invalidante il parametro precedente se false, rispettante il parametro precedente se true
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - la lista di soggetti cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getSubjects(PersonBean user,
                                           boolean master,
                                           boolean getAll,
                                           CodeBean survey)
                                    throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean subj = null;
            AbstractList<ItemBean> subjects = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_SUBJECT);
                pst.clearParameters();
                pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                pst.setBoolean(++nextParam, master);
                pst.setBoolean(++nextParam, getAll);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un soggetto vuoto
                    subj = new ItemBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(subj, rs);
                    // La aggiunge alla lista di elementi trovati
                    subjects.add(subj);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ItemBean>) subjects;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query dei soggetti contingenti in base all'id della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }

    
    /**
     * <p>Estrae un elenco di tutti gli input trovati nella rilevazione corrente.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - la lista di input cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getInputs(PersonBean user,
                                         CodeBean survey)
                                  throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean input = null;
            AbstractList<ItemBean> inputs = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_INPUTS);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea una struttura vuota
                    input = new ItemBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(input, rs);
                    // La aggiunge alla lista di elementi trovati
                    inputs.add(input);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ItemBean>) inputs;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query degli input in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * Façade di {@link DBWrapper#getInputs(PersonBean, int, int, int, CodeBean)}
     * Contestualizza sempre gli input sull'id del sotto/processo ricevuto,
     * cio&egrave; recupera solo gli input collegati al sotto/processo il 
     * cui identificativo riceve come argomento e il cui livello viene
     * passato come parametro.
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idp       identificativo del processo/sottoprocesso anticorruttivo
     * @param level     identificativo del livello di processo di cui si devono recuperare gli input
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - la lista di input cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     * @see it.rol.DBWrapper#getInputs(PersonBean, int, int, int, CodeBean)
     */
    public ArrayList<ItemBean> getInputs(PersonBean user,
                                         int idp,
                                         int level,
                                         CodeBean survey)
                                  throws WebStorageException {
        return getInputs(user, idp, idp, level, survey);
    }
    

    /**
     * <p>Estrae un elenco di input in base all'identificativo
     * del sotto/processo anticorruttivo, oppure estrae un elenco
     * di tutti gli input trovati nella rilevazione corrente e collegati a 
     * processi, indipendentemente dall'id del sotto/processo ricevuto, 
     * a seconda del valore della coppia di parametri (idp, getAll).</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idp       identificativo del processo/sottoprocesso anticorruttivo
     * @param getAll    valore convenzionale; se vale -1 comporta il recupero di tutti gli input, indipendentemente dall'id sotto/processo passato come parametro
     * @param level     identificativo del livello di processo di cui si devono recuperare gli input
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - la lista di input cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getInputs(PersonBean user,
                                         int idp,
                                         int getAll,
                                         int level,
                                         CodeBean survey)
                                  throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean input = null;
            AbstractList<ItemBean> inputs = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                // Calcola la query in funzione del livello (2 = processo_at)
                String query = (level == ELEMENT_LEV_2 ? GET_INPUT_BY_PROCESS_AT : GET_INPUT_BY_SUBPROCESS_AT);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, idp);
                pst.setInt(++nextParam, getAll);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea una struttura vuota
                    input = new ItemBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(input, rs);
                    // La aggiunge alla lista di elementi trovati
                    inputs.add(input);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ItemBean>) inputs;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query degli input in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Estrae un elenco di fasi in base agli estremi 
     * del sotto/processo anticorruttivo.</p>
     * <p>NOTA: fare attenzione al fatto che l'invocazione della populate() 
     * altera i valori di inizializzazione degli attributi dei bean; 
     * per questo motivo non &egrave; possibile fare i test controllando se
     * i valori inizializzati sono maggiori di -2 o -2.0f (che sono i valori
     * di inizializzazione originali nei costruttori dei bean) ma, per verificare
     * se dalla query &egrave; arrivato qualche valore significativo, 
     * bisogner&agrave; testare per valori strettamente maggiori di 0 o di 0.0f.
     * Se si testasse per valori maggiori di -2 o -2.0f il test risulterebbe
     * sempre verificato anche se valori significativi dalla query non 
     * sono arrivati (0 > -2).</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idp       identificativo del processo/sottoprocesso anticorruttivo
     * @param level     identificativo del livello di processo di cui si devono recuperare le fasi
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ActivityBean&gt;</code> - la lista di fasi cercate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<ActivityBean> getActivities(PersonBean user,
                                                 int idp,
                                                 int level,
                                                 CodeBean survey)
                                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1 = null;
            int nextParam = NOTHING;
            ItemBean rawActivity = null;
            ActivityBean activity = null;
            AbstractList<ActivityBean> activities = new ArrayList<>();
            ArrayList<DepartmentBean> depts = null;
            Vector<DepartmentBean> subjects = null;
            // TODO: Controllare se user è superuser
            try {
                // Calcola la query in funzione del livello (2 = processo_at)
                String query = (level == 2 ? GET_ACTIVITIES_BY_PROCESS_AT : GET_ACTIVITIES_BY_SUBPROCESS_AT);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, idp);                
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un oggetto per l'attività
                    activity = new ActivityBean();
                    // Crea una struttura vettoriale per contenere le sue strutture
                    depts = new ArrayList<>();
                    // Crea una struttura vettoriale per contenere i suoi soggetti contingenti
                    subjects = new Vector<>();
                    // Valorizza l'attività col contenuto della query
                    BeanUtil.populate(activity, rs);
                    // Per ogni attività recupera le strutture e i soggetti interessati
                    pst = null;
                    nextParam = NOTHING;
                    pst = con.prepareStatement(GET_STRUCTS_BY_ACTIVITY);
                    pst.clearParameters();
                    pst.setInt(++nextParam, activity.getId());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        // Crea una struttura vuota per l'attività "grezza"
                        rawActivity = new ItemBean();
                        // Valorizza il processo col contenuto della query
                        BeanUtil.populate(rawActivity, rs1);
                        // Recupera gli oggetti correlati all'attività in base agli id
                        if (rawActivity.getCod1() > NOTHING) {
                            depts.add(getStructure(user, rawActivity.getCod1(), ELEMENT_LEV_1, survey.getNome()));
                        }
                        if (rawActivity.getCod2() > NOTHING) {
                            depts.add(getStructure(user, rawActivity.getCod2(), ELEMENT_LEV_2, survey.getNome()));
                        }
                        if (rawActivity.getCod3() > NOTHING) {
                            depts.add(getStructure(user, rawActivity.getCod3(), ELEMENT_LEV_3, survey.getNome()));
                        }
                        if (rawActivity.getCod4() > NOTHING) {
                            depts.add(getStructure(user, rawActivity.getCod4(), ELEMENT_LEV_4, survey.getNome()));
                        }
                        // Recupera i soggetti contingenti
                        int idSubj = Utils.parseInt(rawActivity.getValue1());
                        if (idSubj > NOTHING) {
                            subjects.add(getSubject(user, idSubj, survey));
                        }
                        /* Setta tutti gli altri dati
                        activity.setId(rawActivity.getId());
                        activity.setCodice(rawActivity.getCodice());
                        activity.setNome(rawActivity.getNome());
                        activity.setDescrizione(rawActivity.getInformativa());
                        activity.setOrdinale(rawActivity.getOrdinale());
                        activity.setMandatory(rawActivity.isPrivato());*/
                    }
                    // Setta nell'attività le liste appena calcolate
                    activity.setStrutture(depts);
                    activity.setSoggetti(subjects);
                    // La aggiunge alla lista di elementi trovati
                    activities.add(activity);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ActivityBean>) activities;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query degli input in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Estrae un elenco di output in base agli estremi 
     * del sotto/processo anticorruttivo.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idp       identificativo del processo/sottoprocesso anticorruttivo
     * @param level     identificativo del livello di processo di cui si devono recuperare gli output
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - la lista di output cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getOutputs(PersonBean user,
                                          int idp,
                                          int level,
                                          CodeBean survey)
                                   throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean output = null;
            AbstractList<ItemBean> outputs = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                // Calcola la query in funzione del livello (2 = processo_at)
                String query = (level == 2 ? GET_OUTPUT_BY_PROCESS_AT : GET_OUTPUT_BY_SUBPROCESS_AT);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, idp);                
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un beam vuoto
                    output = new ItemBean();
                    // Lo valorizza col contenuto della query
                    BeanUtil.populate(output, rs);
                    // Lo aggiunge alla lista di elementi trovati
                    outputs.add(output);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ItemBean>) outputs;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query degli output in base all'id del processo at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Estrae l'elenco degli output indipendentemente dal contesto
     * di uno specifico sotto/processo anticorruttivo.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;ProcessBean&gt;</code> - la lista di output trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ProcessBean> getOutputs(PersonBean user,
                                             CodeBean survey)
                                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ProcessBean output = null;
            AbstractList<ProcessBean> outputs = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_OUTPUTS);
                pst.clearParameters();             
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un bean vuoto
                    output = new ProcessBean();
                    // Lo valorizza col contenuto della query
                    BeanUtil.populate(output, rs);
                    // Lo aggiunge alla lista di elementi trovati
                    outputs.add(output);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<ProcessBean>) outputs;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query del registro degli output.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    

    /**
     * <p>Dato un id e una rilevazione, restituisce un output selezionato
     * in base a tali parametri, comprensivo dei processi da esso generati.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param id        identificativo dell'output che si vuol recuperare
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ProcessBean</code> - l'output desiderato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings("static-method")
    public ProcessBean getOutput(PersonBean user,
                                 int id,
                                 CodeBean survey)
                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2 = null;
            int nextParam = NOTHING;
            ProcessBean out = null;
            AbstractList<ProcessBean> processi = null; 
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_OUTPUT);
                pst.clearParameters();
                pst.setInt(++nextParam, id);                
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Crea un output vuoto
                    out = new ProcessBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(out, rs);
                    // Crea la lista di processi per l'output corrente
                    processi = new ArrayList<>();
                    // Recupera i processi generati dall'input prodotto dall'output
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_PROCESS_AT_BY_OUTPUT);
                    pst.clearParameters();
                    pst.setInt(++nextParam, out.getId());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        // Crera un processo vuoto
                        ProcessBean pat = new ProcessBean();
                        // Lo valorizza col risultato della query
                        BeanUtil.populate(pat, rs1);
                        /* == Ne recupera il macroprocesso_at padre == */
                        pst = null;
                        pst = con.prepareStatement(GET_MACRO_AT_BY_CHILD);
                        pst.clearParameters();
                        pst.setInt(1, pat.getId());
                        pst.setInt(2,survey.getId());
                        rs2 = pst.executeQuery();
                        // Punta al padre (se c'è, è solo uno!)
                        if (rs2.next()) {
                            // Prepara il padre
                            ProcessBean mat = new ProcessBean();
                            // Valorizza il padre
                            BeanUtil.populate(mat, rs2);
                            // Aggiunge il padre al figlio
                            pat.setPadre(mat);
                        }
                        // Aggiunge il processo alla lista di processi per l'output trovato
                        processi.add(pat);
                    }
                    out.setProcessi(processi);
                }
                // Tries (just tries) to engage the Garbage Collector
                pst = null;
                // Get_out(put)
                return out;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nel metodo di recupero output.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in una conversione in numero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }        
    }
    
    
    /**
     * <p>Restituisce un Integer corrispondente al wrapper del numero di
     * quesiti trovati dato un identificativo di rilevazione, passato come
     * parametro.</p>
     *
     * @param idSurvey identificativo della rilevazione corrente 
     * @return <code>Integer</code> - il numero di quesiti collegati ad ambiti generici trovati dato l'identificativo della rilevazione
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public Integer getQuestionsAmountBySurvey(int idSurvey)
                                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            Integer tot = null;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_QUESTION_AMOUNT_BY_SURVEY);
                pst.clearParameters();
                pst.setInt(1, idSurvey);
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Prepara bean di appoggio per il valore di count(*)
                    CodeBean amount = new CodeBean();
                    // Valorizza il bean di appoggio
                    BeanUtil.populate(amount, rs);
                    // Incapsula il valore in un Wrapper di tipo primitivo
                    tot = new Integer(amount.getInformativa());
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return tot;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Oggetto CodeBean.informativa non valorizzato; problema nel metodo di estrazione del numero di quesiti data una rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in una conversione in numero; verificare che il valore dell\'informativa sia convertibile in numero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "QuestionBean non valorizzato; problema nella query dei quesiti.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un Integer corrispondente al wrapper del numero di
     * quesiti trovati dati gli estremi di un'intervista, passati come
     * parametri.</p>
     * <p>Nota: l'intervista non &egrave; stata pensata come un'entit&agrave;
     * fisica ma come un set di risposte, accomunate tutte dalla stessa
     * data ed ora. Per gli scopi dell'applicazione rol questa soluzione
     * in una prima fase si sviluppo va bene perch&eacute; l'inserimento 
     * delle risposte non &egrave distribuito ma centralizzato. 
     * In tale fase non esiste quindi un identificativo dell'intervista 
     * da passare, ma solo una data ed un'ora, cui ogni risposta
     * accomunata dalla stessa intervista deve fare capo. Successivamente
     * ha senso concepire l'intervista come un'entit&agrave; dotata di un
     * suo identificativo, e considerare le risposte accoumunate non in base 
     * a una marca temporale ma piuttosto in base alla chiave esterna 
     * di tale identificativo. Ci&ograve; per prevenire l'evenienza di
     * un improbabile, ma non impossibile, salvataggio di due distinti 
     * set di risposte nella stessa data ed ora.</p>
     * 
     * @param params    mappa contenente i parametri di navigazione
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>Integer</code> - il numero di quesiti collegati ad una stessa marca temporale richiesta
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public Integer getQuestionsAmountWithAnswerByInterview(HashMap<String, LinkedHashMap<String, String>> params,
                                                           CodeBean survey)
                                                    throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            Integer tot = null;
            // Dizionario dei parametri temporali
            LinkedHashMap<String, String> surv = params.get(PARAM_SURVEY);
            try {
                // TODO: Controllare se user è superuser
                // Recupera dai parametri la data della marca temporale delle risposte
                String dateAsString = (!surv.get("d").equals(VOID_STRING) ? surv.get("d") : VOID_STRING);
                // Recupera dai parametri l'ora della marca temporale delle risposte
                String time = (!surv.get("t").equals(VOID_STRING) ? surv.get("t").replaceAll("_", ":") : VOID_STRING);
                // Converte la data recuperata come String in una java.util.Date
                java.util.Date dateAsDate = Utils.format(dateAsString, DATA_GENERAL_PATTERN, DATA_SQL_PATTERN);
                // Imposta la query
                pst = con.prepareStatement(GET_QUESTION_AMOUNT_WITH_ANSWER_BY_INTERVIEW);
                pst.clearParameters();
                // Converte la data trasformata in java.util.Date in una java.sql.Date
                pst.setDate(1, Utils.convert(dateAsDate));
                // Converte l'ora recuperata come String in un oggetto di tipo java.sql.Time
                pst.setTime(2, Utils.format(time, TIME_SQL_PATTERN));
                pst.setInt(3, survey.getId());
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Prepara bean di appoggio per il valore di count(*)
                    CodeBean amount = new CodeBean();
                    // Valorizza il bean di appoggio
                    BeanUtil.populate(amount, rs);
                    // Incapsula il valore in un Wrapper di tipo primitivo
                    tot = new Integer(amount.getInformativa());
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return tot;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Oggetto CodeBean.informativa non valorizzato; problema nel metodo di estrazione del numero di quesiti data una rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (CommandException ce) {
                String msg = FOR_NAME + "Si e\' verificato un problema in una conversione di tipi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + ce.getMessage(), ce);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "QuestionBean non valorizzato; problema nella query dei quesiti.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    

    /**
     * <p>Data una rilevazione, restituisce un ArrayList di macroprocessi 
     * censiti dall'anticorruzione ad essa afferenti, contenenti ciascuno 
     * i processi figli al proprio interno. Ogni figlio conterr&agrave;
     * i relativi figli.</p>
     * <p>Deve recuperare solo i macroprocessi su cui un utente, 
     * il cui username viene passato come argomento, ha i diritti di accesso 
     * (in base al ruolo <em>per se</em>).</p>
     *
     * @param user oggetto rappresentante la persona loggata
     * @param codeSurvey identificativo della rilevazione di cui si vogliono recuperare i macroprocessi
     * @return <code>ArrayList&lt;ProcessBean&gt;</code> - un Vector di ProcessBean, che rappresentano i macroprocessi su cui l'utente ha i diritti di lettura
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "null" })
    public ArrayList<ProcessBean> getMacroAtBySurvey(PersonBean user,
                                                     String codeSurvey)
                                              throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs, rs1, rs2 = null;
        ProcessBean macro = null;
        ProcessBean processo = null;
        ProcessBean sottoprocesso = null;
        CodeBean rilevazione = null;
        AbstractList<ProcessBean> macroprocessi = new ArrayList<>();
        AbstractList<ProcessBean> processi = null;
        AbstractList<ProcessBean> sottoprocessi = null;
        int idThru = NOTHING;   // id globale
        try {
            // TODO: Controllare se user è superuser
            con = rol_manager.getConnection();
            pst = con.prepareStatement(GET_MACRO_AT_BY_SURVEY);
            pst.clearParameters();
            pst.setString(1, codeSurvey);
            rs = pst.executeQuery();
            while (rs.next()) {
                // Incrementa l'id globale
                ++idThru;
                // Crea un macroprocesso vuoto
                macro = new ProcessBean();
                // Istanzia una struttura vettoriale per contenere i suoi processi
                processi = new Vector<>();
                // Valorizza il macroprocesso col contenuto della query
                BeanUtil.populate(macro, rs);
                // Ne imposta il livello
                macro.setLivello(1);
                // Recupera la rilevazione
                rilevazione = getSurvey(macro.getIdRilevazione(), macro.getIdRilevazione());
                // Imposta la rilevazione
                macro.setRilevazione(rilevazione);
                // Genera il codice globale
                macro.setTag(String.valueOf(idThru + DOT + macro.getId() + DASH + macro.getLivello()));
                // Recupera i processi del macroprocesso
                pst = null;
                pst = con.prepareStatement(GET_PROCESSI_AT_BY_MACRO);
                pst.clearParameters();
                pst.setInt(1, macro.getId());
                pst.setString(2, codeSurvey);
                rs1 = pst.executeQuery();
                while (rs1.next()) {
                    processo = new ProcessBean();
                    // Istanzia una struttura vettoriale per contenere i suoi sottoprocessi
                    sottoprocessi = new Vector<>();
                    // Valorizza il processo col contenuto della query
                    BeanUtil.populate(processo, rs1);
                    // Ne imposta il livello
                    processo.setLivello(2);
                    // Genera il codice globale
                    processo.setTag(String.valueOf(idThru + DOT + processo.getId() + DASH + processo.getLivello()));
                    // Recupera i sottoprocessi del processo
                    pst = null;
                    pst = con.prepareStatement(GET_SOTTOPROCESSI_AT_BY_PROCESS);
                    pst.clearParameters();
                    pst.setInt(1, processo.getId());
                    pst.setString(2, codeSurvey);
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Crea un sottoprocesso vuoto
                        sottoprocesso = new ProcessBean();
                        // Lo valorizza col contenuto della query
                        BeanUtil.populate(sottoprocesso, rs2);
                        // Ne imposta il livello
                        sottoprocesso.setLivello(3);
                        // Genera il codice globale
                        sottoprocesso.setTag(String.valueOf(idThru + DOT + sottoprocesso.getId() + DASH + sottoprocesso.getLivello()));
                        // Lo aggiunge alla lista dei sottoprocessi trovati
                        sottoprocessi.add(sottoprocesso);
                    }
                    // Imposta i sottoprocessi
                    processo.setProcessi(sottoprocessi);
                    // Aggiunge il processo valorizzato all'elenco
                    processi.add(processo);
                }
                // Imposta i processi
                macro.setProcessi(processi);
                // Aggiunge il macroprocesso valorizzato all'elenco
                macroprocessi.add(macro);
                // It tries to dereference some object
                rs1 = rs2 = null;
            }
            // Tries (just tries) to engage the Garbage Collector
            pst = null;
            // Get out
            return (ArrayList<ProcessBean>) macroprocessi;
        } catch (AttributoNonValorizzatoException anve) {
            String msg = FOR_NAME + "Oggetto ProcessBean.some non valorizzato; problema nel metodo di estrazione dei processi/macroprocessi.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + anve.getMessage(), anve);
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto ProcessBean non valorizzato; problema nella query dei processi/macroprocessi..\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }

    
    /* (non-Javadoc)
     * @see Query#getQueryMacroByStruct(int, byte, java.lang.String)
     */
    @SuppressWarnings("javadoc")
    @Override
    public String getQueryMacroSubProcessAtBySurvey(int idP, byte level, int idSur) {
        String tableClause = null;
        switch(level) {
            case ELEMENT_LEV_1:
                tableClause = " AND MAT.id = " + idP;
                break;
            case ELEMENT_LEV_2:
                tableClause = " AND PAT.id = " + idP;
                break;
            case ELEMENT_LEV_3:
                tableClause = " AND SAT.id = " + idP;
                break;
            default:
                tableClause = VOID_STRING;
                break;
        }
        final String GET_MACRO_AT_BY_SURVEY_AS_LIST =
                "SELECT DISTINCT" +
                        "       AR.codice               AS \"codice\"" +
                        "   ,   AR.nome                 AS \"nome\"" +
                        "   ,   AR.ordinale" +
                        "   ,   MAT.id                  AS \"id\"" +
                        "   ,   MAT.codice              AS \"informativa\"" +
                        "   ,   MAT.nome                AS \"nomeReale\"" +
                        "   ,   MAT.ordinale            AS \"ordinale\"" +
                        "   ,   MAT.id_rilevazione" +
                        "   ,   PAT.id" +
                        "   ,   PAT.codice              AS \"url\"" +
                        "   ,   PAT.nome                AS \"labelWeb\"" +
                        "   ,   PAT.ordinale" +
                        "   ,   PAT.id_rilevazione" +
                        "   ,   (SELECT count(*) FROM input_processo_at INPAT WHERE INPAT.id_processo_at = PAT.id AND INPAT.id_rilevazione = PAT.id_rilevazione)    AS \"cod1\"" +
                        "   ,   (SELECT count(*) FROM attivita A WHERE A.id_processo_at = PAT.id AND A.id_rilevazione = PAT.id_rilevazione)                         AS \"cod2\"" +
                        "   ,   (SELECT count(*) FROM output_processo_at OUTPAT WHERE OUTPAT.id_processo_at = PAT.id AND OUTPAT.id_rilevazione = PAT.id_rilevazione) AS \"cod3\"" +
                        "   ,   I.nome                  AS \"extraInfo1\"" +
                        "   ,   lag(I.nome,1) over(ORDER BY AR.ordinale, MAT.codice, MAT.ordinale, PAT.ordinale, SAT.ordinale, I.nome)  AS \"extraInfo2\"" +
                        "   ,   A.nome                  AS \"extraInfo3\"" +
                        "   ,   O.nome                  AS \"extraInfo4\"" +
                        "   ,   SAT.id" +
                        "   ,   SAT.codice              AS \"icona\"" +
                        "   ,   SAT.nome                AS \"extraInfo\"" +
                        "   ,   SAT.ordinale" +
                        "   FROM macroprocesso_at MAT" +
                        "       INNER JOIN rilevazione R ON MAT.id_rilevazione = R.id" +
                        "       LEFT JOIN area_rischio AR ON MAT.id_area_rischio = AR.id" +
                        "       LEFT JOIN processo_at PAT ON PAT.id_macroprocesso_at = MAT.id" +
                        "       LEFT JOIN input_processo_at INPAT ON INPAT.id_processo_at = PAT.id" + 
                        "       LEFT JOIN input I ON INPAT.id_input = I.id" +
                        "       LEFT JOIN attivita A ON A.id_processo_at = PAT.id" +
                        "       LEFT JOIN output_processo_at OUTPAT ON OUTPAT.id_processo_at = PAT.id" +
                        "       LEFT JOIN output O ON OUTPAT.id_output = O.id" +
                        "       LEFT JOIN sottoprocesso_at SAT ON SAT.id_processo_at = PAT.id" +
                        "   WHERE R.id = " + idSur + 
                        "       AND PAT.id_rilevazione = " + idSur +
                                tableClause +
                        "   ORDER BY AR.ordinale, MAT.codice, MAT.ordinale, PAT.ordinale, SAT.ordinale";
        return GET_MACRO_AT_BY_SURVEY_AS_LIST;
    }
    
    
    /**
     * <p>Data una rilevazione, restituisce un ArrayList di macroprocessi 
     * censiti dall'anticorruzione ad essa afferenti, corredati, sullo
     * stesso record, degli estremi dei processi e sottoprocessi anticorrutivi
     * ad essi collegati, delle aree di rischio e di altri indicatori.</p>
     * <p>Questa estrazione, ridondante e non normalizzata, &egrave;
     * adatta a generare file csv e simili set di tuple denormalizzate.</p>
     *
     * @param user      oggetto rappresentante la persona loggata
     * @param idMPSAT   identificativo di un macroprocesso, di un processo o di un sottoprocesso anticorruttivo 
     * @param level     insieme in cui cercare l'identificativo (1 = macroprocesso_at | 2 = processo_at | 3 = sottoprocesso_at)
     * @param survey    oggetto rilevazione di cui si vogliono recuperare i macroprocessi, i processi e relative informazioni
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - un Vector di ItemBean, ciascuno rappresentante una tupla completa
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<ItemBean> getMacroSubProcessAtBySurvey(PersonBean user,
                                                            int idMPSAT,
                                                            byte level,
                                                            CodeBean survey)
                                                     throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            ItemBean item = null;
            AbstractList<ItemBean> macroprocessi = new ArrayList<>();
            try {
                // TODO: Controllare se user è superuser
                String query = getQueryMacroSubProcessAtBySurvey(idMPSAT, level, survey.getId());
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un item vuoto
                    item = new ItemBean();
                    // Valorizza l'item col contenuto della query
                    BeanUtil.populate(item, rs);
                    // Aggiunge l'item all'elenco
                    macroprocessi.add(item);
                }
                // Tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<ItemBean>) macroprocessi;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo identificativo della rilevazione non valorizzato; problema nel metodo di estrazione dei processi/macroprocessi denormalizzati.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query dei macroprocessi denormalizzati.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Dato un id o un codice, restituisce un ProcessBean che incapsula
     * i dati di un macroprocesso, processo o sottoprocesso, determinato in base
     * al livello passato come parametro.<ul>
     * <li>&Egrave; possibile passare o un id o un codice 
     * e il processo verr&agrave; recuperato in ogni caso (se si conosce l'ID 
     * ma non il codice, passare una stringa qualunque come codice, p.es.
     * VOID_STRING; l'importante &egrave; che non corrisponda a un codice
     * realmente esistente);</li> 
     * <li>se vengono passati entrambi, purch&eacute; attinenti allo stesso
     * processo, il risultato sar&agrave; lo stesso che si ottiene passando
     * uno solo dei due;</li> 
     * <li>bisogna invece evitare di passare un id ed un codice relativi a
     * due processi diversi, perch&eacute; in questo caso ne verr&agrave; 
     * restituito uno solo, ottenendo un comportamento indesiderabile.</li>
     * </ul></p>
     *
     * @param user      oggetto rappresentante la persona loggata
     * @param idMPSAT   identificativo di un macroprocesso, di un processo o di un sottoprocesso anticorruttivo 
     * @param codeMPSAT codice di un macroprocesso, di un processo o di un sottoprocesso anticorruttivo 
     * @param level     insieme in cui cercare l'identificativo (1 = macroprocesso_at | 2 = processo_at | 3 = sottoprocesso_at)
     * @param survey    oggetto rilevazione di cui si vogliono recuperare i macroprocessi, i processi e relative informazioni
     * @return <code>ProcessBean</code> - un oggetto corrispondente all'elemento di id fornito come argomento nell'insieme desiderato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ProcessBean getMacroSubProcessAtByIdOrCode(PersonBean user,
                                                      int idMPSAT,
                                                      String codeMPSAT,
                                                      byte level,
                                                      CodeBean survey)
                                               throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            ProcessBean item = null;
            try {
                // TODO: Controllare se user è superuser
                String query = getQueryMacroSubProcessAtByIdOrCode(idMPSAT, codeMPSAT, level, survey.getId());
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Crea un item vuoto
                    item = new ProcessBean();
                    // Valorizza l'item col contenuto della query
                    BeanUtil.populate(item, rs);
                }
                // Tries to engage the Garbage Collector
                pst = null;
                // Get out
                return item;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo identificativo della rilevazione non valorizzato; problema nel metodo di estrazione dei macro/sub/process.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Restituisce un ArrayList contenente tutti gli ambiti di analisi trovati
     * nella rilevazione corrente.</p>
     *
     * @param user     oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - un vettore ordinato di ItemBean, che rappresentano gli ambiti di analisi trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getAmbits(PersonBean user,
                                         CodeBean survey)
                                  throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            AbstractList<ItemBean> ambits = new ArrayList<>();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_AMBIT);
                pst.clearParameters();
                pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                pst.setInt(++nextParam, survey.getId());
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Punta all'àmbito
                while (rs.next()) {
                    // Prepara l'àmbito
                    ItemBean ambit = new ItemBean();
                    // Valorizza l'àmbito
                    BeanUtil.populate(ambit, rs);
                    // Aggiunge l'àmbito al quesito
                    ambits.add(ambit);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<ItemBean>) ambits;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "QuestionBean non valorizzato; problema nella query dei quesiti.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Data una rilevazione restituisce
     * un ArrayList di domande da sottoporre per rilevare i rischi.</p>
     * <p><strong>Il metodo &egrave; ricorsivo</strong> e funziona 
     * richiamando se stesso per arricchire in una passata successiva 
     * la lista di quesiti trovati.</p>
     * <p>La prima volta che viene eseguito, riceve come identificativi interi 
     * il valore convenzionale -1 e quindi recupera un elenco; 
     * per ogni quesito trovato, recupera gli identificativi di risorse 
     * collegate al quesito, inserendoli in attributi temporanei; 
     * quindi utilizza immediatamente tali valori per ottenere oggetti 
     * completi, che inserisce come attributi a loro volta del bean 
     * che inizialmente conteneva i valori temporanei.<br />
     * Quando richiama se stesso, non passa pi&uacute; il valore -1 ma 
     * il vero id del quesito corrente, di cui si vuol recuperare 
     * il quesito padre, se esiste, aggiungendolo al quesito corrente 
     * e aggiungendo finalmente questo all'elenco.<br /> 
     * Quindi termina l'esecuzione.</p>
     * <p>Il metodo quindi pu&ograve; essere utilizzato
     * <ul>
     * <li>sia per ottenere una lista di quesiti,</li> 
     * <li>sia per ottenere uno specifico quesito (sia pure
     * sotto forma di lista, perch&eacute; ovviamente il tipo restituito 
     * pu&ograve; essere solo uno).</li></ul> 
     * <p><dl><dt>Se si vuol ottenere una lista</dt>
     * <dd>bisogna passare un valore qualunque
     * sul primo parametro e -1 sul secondo parametro.</dd>
     * <dt>Se si vuol ottenere un quesito</dt>
     * <dd>bisogna passare l'identificativo
     * del quesito sia sul primo sia sul secondo parametro.</dd></dl></p>
     *
     * @param user          oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey        oggetto contenente i dati della rilevazione
     * @param idQuestion    identificativo di uno specifico quesito
     * @param getAll        valore convenzionale; se vale -1 comporta il recupero di tutti i quesiti, indipendentemente dall'id passato come parametro
     * @return <code>ArrayList&lt;QuestionBean&gt;</code> - un Vector di QuestionBean, che rappresentano le domande atte a rilevare i rischi corruttivi
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<QuestionBean> getQuestions(PersonBean user,
                                                CodeBean survey,
                                                int idQuestion,
                                                int getAll)
                                         throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2, rs3, rs4 = null;
            QuestionBean question = null;
            AbstractList<QuestionBean> questions = new ArrayList<>();
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_QUESTIONS);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                pst.setInt(++nextParam, idQuestion);
                pst.setInt(++nextParam, getAll);
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Azzera il conto dei parametri
                    nextParam = NOTHING;
                    // Crea una domanda vuota
                    question = new QuestionBean();
                    // La valorizza col contenuto della query
                    BeanUtil.populate(question, rs);
                    /* == Recupera l'àmbito == */
                    pst = null;
                    pst = con.prepareStatement(GET_AMBIT);
                    pst.clearParameters();
                    pst.setInt(++nextParam, question.getCod1());
                    pst.setInt(++nextParam, question.getCod1());
                    pst.setInt(++nextParam, survey.getId());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    // Punta all'àmbito
                    if (rs1.next()) {
                        // Prepara l'àmbito
                        CodeBean ambit = new CodeBean();
                        // Valorizza l'àmbito
                        BeanUtil.populate(ambit, rs1);
                        // Aggiunge l'àmbito al quesito
                        question.setAmbito(ambit);
                    }
                    /* == Recupera il tipo di quesito == */
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_QUESTION_TYPE);
                    pst.clearParameters();
                    pst.setInt(++nextParam, question.getCod2());
                    pst.setInt(++nextParam, question.getCod2());
                    rs2 = pst.executeQuery();
                    // Punta al tipo di quesito
                    if (rs2.next()) {
                        // Prepara il tipo di quesito
                        CodeBean type = new CodeBean();
                        // Valorizza il tipo di quesito
                        BeanUtil.populate(type, rs2);
                        // Aggiunge il tipo al quesito
                        question.setTipo(type);
                    }
                    /* == Recupera il tipo di formulazione == */
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_QUESTION_WORDING);
                    pst.clearParameters();
                    pst.setInt(++nextParam, question.getCod3());
                    pst.setInt(++nextParam, question.getCod3());
                    rs3 = pst.executeQuery();
                    // Punta al tipo di formulazione
                    if (rs3.next()) {
                        // Prepara il tipo di formulazione
                        ItemBean wording = new ItemBean();
                        // Valorizza il tipo di formulazione
                        BeanUtil.populate(wording, rs3);
                        // Aggiunge il tipo di formulazione al quesito
                        question.setTipoFormulazione(wording);
                    }
                    /* == Recupera i quesiti figli == */
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_QUESTIONS_BY_QUESTION);
                    pst.clearParameters();
                    pst.setInt(++nextParam, survey.getId());
                    pst.setInt(++nextParam, question.getId());
                    rs4 = pst.executeQuery();
                    ArrayList<QuestionBean> children = null;
                    // Punta ai quesiti figli
                    while (rs4.next()) {
                        // Prepara la lista di figli
                        children = new ArrayList<>();
                        // Prepara il quesito figlio
                        QuestionBean child = new QuestionBean();
                        // Valorizza il quesito figlio
                        BeanUtil.populate(child, rs4);
                        // Aggiunge il figlio ai figli
                        children.add(child);
                    }
                    question.setChildQuestions(children);
                    /* == Recupera il quesito padre (richiamando se stesso) == */
                    ArrayList<QuestionBean> fatherAsList = getQuestions(user, survey, question.getCod4(), question.getCod4());
                    if (fatherAsList != null && !fatherAsList.isEmpty()) {
                        // Recupera ricorsivamente il padre
                        QuestionBean father = fatherAsList.get(NOTHING);
                        // Aggiunge il padre al quesito
                        question.setParentQuestion(father);
                        // Aggiunge il quesito valorizzato all'elenco dei quesiti
                        questions.add(question);
                    } else {
                        // Deve aggiungere il quesito perché alla prossima esce
                        questions.add(question);
                        // Condizione di uscita
                        continue;
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<QuestionBean>) questions;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "QuestionBean non valorizzato; problema nella query dei quesiti.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Estrae un elenco di risposte ad una serie di quesiti 
     * in funzione di una serie di parametri 
     * e nel contesto di una data rilevazione.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param params    mappa contenente i parametri di navigazione
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;QuestionBean&gt;</code> - la lista di risposte trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<QuestionBean> getAnswers(PersonBean user,
                                              HashMap<String, LinkedHashMap<String, String>> params,
                                              CodeBean survey)
                                       throws WebStorageException { 
        // Resource 'con' should be managed by try-with-resource
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            QuestionBean question = null;
            QuestionBean answer = null;
            AbstractList<QuestionBean> answers = new ArrayList<>();
            // Carica la tabella che ad ogni rilevazione associa il numero di quesiti corrispondenti
            ConcurrentHashMap<String, Integer> questionAmounts = ConfigManager.getQuestionAmount();
            // TODO: Controllare se user è superuser
            try {
                // Recupera il numero di quesiti associati alla rilevazione
                int limit = questionAmounts.get(survey.getNome()).intValue();
                // Costruisce la query di selezione delle risposte
                String query = getQueryAnswers(params, survey.getId(), limit, GET_ALL_BY_CLAUSE, GET_ALL);
                // Prepara l'estrazione
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                // Per ogni record
                while (rs.next()) {
                    // Crea un oggetto per la risposta
                    answer = new QuestionBean();
                    // Lo valorizza col contenuto della query
                    BeanUtil.populate(answer, rs);
                    // Recupera il quesito della risposta sotto forma di lista tramite il metodo ricorsivo
                    ArrayList<QuestionBean> questionAsList = getQuestions(user, survey, answer.getLivello(), answer.getLivello());
                    // Assunzione: la relazione tra quesito e risposta è 1 : 1
                    question = questionAsList.get(NOTHING);
                    // Aggiunge al quesito la risposta corrente
                    question.setAnswer(answer);
                    // Lo aggiunge alla lista di risposte trovate
                    answers.add(question);
                }
                // Closes the statement
                pst.close();
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<QuestionBean>) answers;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione delle risposte.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query SQL o nella chiusura dello statement.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /* (non-Javadoc)
     * @see Query#getQueryAnswers(ItemBean, int);
     */
    @SuppressWarnings("javadoc")
    @Override
    public String getQueryAnswers(InterviewBean params,
                                  int idSurvey) 
                           throws AttributoNonValorizzatoException,
                                  WebStorageException {
        String idStrLiv1 = null;
        String idStrLiv2 = null;
        String idStrLiv3 = null;
        String idStrLiv4 = null;
        // Controllo sull'input: se manca data o ora è inutile perdere tempo
        if (params.getDataUltimaModifica() == null || params.getDataUltimaModifica() == new Date(0)) {
            String msg = FOR_NAME + "Impossibile recuperare le risposte in assenza di una data significativa.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg);
        }
        if (params.getOraUltimaModifica() == null || params.getOraUltimaModifica().equals(VOID_STRING)) {
            String msg = FOR_NAME + "Impossibile recuperare le risposte in assenza di un\'ora significativa.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg);
        }
        // Preparazione dei parametri
        if (params.getStruttura() != null) {
            idStrLiv1 = (params.getStruttura().getId() > BEAN_DEFAULT_ID) ? String.valueOf(params.getStruttura().getId()) : VOID_STRING;
            if (params.getStruttura().getFiglie() != null) {
                idStrLiv2 = (params.getStruttura().getFiglie().get(NOTHING).getId() > BEAN_DEFAULT_ID) ? String.valueOf(params.getStruttura().getFiglie().get(NOTHING).getId()) : VOID_STRING;
                if (params.getStruttura().getFiglie().get(NOTHING).getFiglie() != null) {
                    idStrLiv3 = (params.getStruttura().getFiglie().get(NOTHING).getFiglie().get(NOTHING).getId() > BEAN_DEFAULT_ID) ? String.valueOf(params.getStruttura().getFiglie().get(NOTHING).getFiglie().get(NOTHING).getId()) : VOID_STRING;
                    if (params.getStruttura().getFiglie().get(NOTHING).getFiglie().get(NOTHING).getFiglie() != null) {
                        idStrLiv4 = (params.getStruttura().getFiglie().get(NOTHING).getFiglie().get(NOTHING).getFiglie().get(NOTHING).getId() > BEAN_DEFAULT_ID) ? String.valueOf(params.getStruttura().getFiglie().get(NOTHING).getFiglie().get(NOTHING).getFiglie().get(NOTHING).getId()) : VOID_STRING;
                    }
                }
            }
        }

        String idProLiv1 = /*(params.getCod1() > BEAN_DEFAULT_ID) ? String.valueOf(params.getCod1()) :*/ VOID_STRING;
        String idProLiv2 = /*(params.getCod2() > BEAN_DEFAULT_ID) ? String.valueOf(params.getCod2()) :*/ VOID_STRING;
        String idProLiv3 = /*(params.getCod3() > BEAN_DEFAULT_ID) ? String.valueOf(params.getCod3()) :*/ VOID_STRING;
        String date = String.valueOf(params.getDataUltimaModifica());
        String time = String.valueOf(params.getOraUltimaModifica());
        // Clausole
        StringBuffer clause = new StringBuffer("R.id_rilevazione = " + idSurvey);
        // Filtro per id struttura_*
        if (idStrLiv1 != null && !idStrLiv1.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_struttura_liv1 = " + idStrLiv1);
        }
        if (idStrLiv2 != null && !idStrLiv2.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_struttura_liv2 = " + idStrLiv2);
        }
        if (idStrLiv3 != null && !idStrLiv3.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_struttura_liv3 = " + idStrLiv3);
        }
        if (idStrLiv4 != null && !idStrLiv4.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_struttura_liv4 = " + idStrLiv4);
        }
        // Filtro per id *processo_at
        if (!idProLiv1.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_macroprocesso_at = " + idProLiv1);
        }
        if (!idProLiv2.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_processo_at = " + idProLiv2);
        }
        if (!idProLiv3.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.id_sottoprocesso_at = " + idProLiv3);
        }
        // Filtro per data e ora
        if (!date.equals(VOID_STRING)) {
            clause.append(BLANK_SPACE).append("AND R.data_ultima_modifica = '" + date + "'");
        }
        if (!time.equals(VOID_STRING)) {
            //String timeFormat = time.replaceAll("_", ":")
            clause.append(BLANK_SPACE).append("AND R.ora_ultima_modifica = '" + time + "'");
        }
        // Query
        final String GET_ANSWERS =
                "SELECT DISTINCT" +
                "       R.id                        AS \"id\"" +
                "   ,   R.valore                    AS \"nome\"" +
                "   ,   R.note                      AS \"informativa\"" +
                "   ,   R.ordinale                  AS \"ordinale\"" +
                "   ,   R.id_struttura_liv1         AS \"value1\"" +
                "   ,   R.id_struttura_liv2         AS \"value2\"" +
                "   ,   R.id_struttura_liv3         AS \"value3\"" +
                "   ,   R.id_struttura_liv4         AS \"value4\"" +
                "   ,   R.id_macroprocesso_at       AS \"cod1\""   +
                "   ,   R.id_processo_at            AS \"cod2\""   +
                "   ,   R.id_sottoprocesso_at       AS \"cod3\""   +
                "   ,   R.id_rilevazione            AS \"cod4\"" + 
                "   ,   R.id_quesito                AS \"livello\"" +
                "   ,   R.data_ultima_modifica      AS \"extraInfo\"" +
                "   ,   R.ora_ultima_modifica       AS \"labelWeb\"" +
                "   ,   AM.id" +
                "   FROM risposta R" +
                "       INNER JOIN quesito Q ON R.id_quesito = Q.id" +
                "       INNER JOIN ambito_analisi AM ON Q.id_ambito_analisi = AM.id" +
                "   WHERE " + clause +
                "   ORDER BY R.data_ultima_modifica DESC, R.ora_ultima_modifica DESC, AM.id"; 
        return GET_ANSWERS;
    }
    
    
    /**
     * <p>Estrae un elenco di risposte ad una serie di quesiti 
     * in funzione di una serie di parametri 
     * e nel contesto di una data rilevazione.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param params    oggetto contenente i parametri di navigazione
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;QuestionBean&gt;</code> - la lista di risposte trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<QuestionBean> getAnswers(PersonBean user,
                                              InterviewBean params,
                                              CodeBean survey)
                                       throws WebStorageException { 
        // Resource 'con' should be managed by try-with-resource
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            QuestionBean question = null;
            QuestionBean answer = null;
            AbstractList<QuestionBean> answers = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                // Costruisce la query di selezione delle risposte
                String query = getQueryAnswers(params, survey.getId());
                // Prepara l'estrazione
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                // Per ogni record
                while (rs.next()) {
                    // Crea un oggetto per la risposta
                    answer = new QuestionBean();
                    // Lo valorizza col contenuto della query
                    BeanUtil.populate(answer, rs);
                    // Recupera il quesito della risposta sotto forma di lista tramite il metodo ricorsivo
                    ArrayList<QuestionBean> questionAsList = getQuestions(user, survey, answer.getLivello(), answer.getLivello());
                    // Assunzione: la relazione tra quesito e risposta è 1 : 1
                    question = questionAsList.get(NOTHING);
                    // Aggiunge al quesito la risposta corrente
                    question.setAnswer(answer);
                    // Lo aggiunge alla lista di risposte trovate
                    answers.add(question);
                }
                // Closes the statement
                pst.close();
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<QuestionBean>) answers;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione delle risposte.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query SQL o nella chiusura dello statement.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Estrae un elenco completo di indicatori</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - la lista di indicatori cercati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<CodeBean> getIndicators(PersonBean user,
                                             CodeBean survey)
                                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            CodeBean indicator = null;
            AbstractList<CodeBean> indicators = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                // Calcola la query in funzione del livello (2 = processo_at)
                pst = con.prepareStatement(GET_INDICATORS);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());                
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea un oggetto
                    indicator = new CodeBean();
                    // Lo valorizza col contenuto della query
                    BeanUtil.populate(indicator, rs);
                    // Lo aggiunge alla lista di elementi trovati
                    indicators.add(indicator);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get Out
                return (ArrayList<CodeBean>) indicators;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean; verificare identificativo della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query degli indicatori in base all\'id della rilevazione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }

    
    /**
     * <p>Restituisce un HashMap contenente insiemi di identificativi dei quesiti
     * indicizzati per codice di indicatore.</p>
     *
     * @param user     oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey   oggetto rilevazione
     * @return <code>HashMap&lt;String&comma; LinkedList&lt;Integer&gt;&gt;</code> - dictionary con ogni entry costituita dal codice indicatore (chiave) e dalla lista degli identificativi dei quesiti ad esso associati (valore)
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public HashMap<String, LinkedList<Integer>> getQuestionsByIndicator(PersonBean user,
                                                                        CodeBean survey)
                                                                 throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<CodeBean> couples = new ArrayList<>();
            HashMap<String, LinkedList<Integer>> questionsIndicator = new HashMap<>();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_QUESTIONS_BY_INDICATOR);
                pst.clearParameters();
                pst.setInt(1, survey.getId());
                pst.setInt(2, survey.getId());
                rs = pst.executeQuery();
                // Punta alla coppia indicatore-quesito
                while (rs.next()) {
                    // Prepara, valorizza e aggiunge il bean
                    CodeBean couple = new CodeBean();
                    BeanUtil.populate(couple, rs);
                    couples.add(couple);
                }
                // Indice di tupla
                int index = 0;
                // Lista linkata di identificativi quesiti corrispondenti a codici chiave
                LinkedList<Integer> ids = new LinkedList<>();
                // Scorre i bean trovati per raggrupparli in una tabella indicizzata per codice indicatore
                while (index < couples.size()) {
                    // Ottiene la coppia codice_indicatore-id_quesito
                    CodeBean c1 = couples.get(index);
                    // Mette in una variabile il codice indicatore 
                    String cod1 = c1.getNome();
                    // Mette in una variabile l'id quesito
                    Integer idq1 = new Integer(c1.getId());
                    // Se l'id quesito non c'è già nella lista da collegare all'indicatore...
                    if (!ids.contains(idq1) ) {
                        // ...lo aggiunge
                        ids.add(idq1);
                    }
                    // Incrementa l'indice generale
                    index++;
                    // Controlla che non siamo fuori tabella
                    if (index < couples.size()) {
                        // Ottiene la successiva coppia codice_indicatore-id_quesito
                        CodeBean c2 = couples.get(index);
                        // Mette in una variabile il nuovo codice indicatore
                        String cod2 = c2.getNome();
                        // Se il nuovo indicatore è uguale al vecchio indicatore...
                        if (cod1.equals(cod2)) {
                            // ...aggiunge il nuovo id quesito alla lista esistente
                            Integer idq2 = new Integer(c2.getId());
                            ids.add(idq2);
                        } else {
                            // Se il nuovo indicatore è diverso dal vecchio indicatore
                            questionsIndicator.put(cod1, ids);
                            // Azzera la lista degli id quesiti associati
                            ids = new LinkedList<>();
                            // Fa un altro giro
                            continue;
                        }
                    } else {
                        // Aggiunge l'ultimo ed esce (in automatico perché stiamo puntando all'ultimo)
                        questionsIndicator.put(cod1, ids);
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return questionsIndicator;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione dei quesiti abbinati agli indicatori.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "QuestionBean non valorizzato; problema nella query dei quesiti.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Estrae un elenco di interviste definita ciascuna come un insieme 
     * di riposte a quesiti associati a una data rilevazione.<br />
     * L'insieme di risposte viene identificato a partire da una chiave di fatto,
     * costituita dai seguenti campi:<ul>
     * <li>id struttura liv1, liv2, liv3, liv4</li>
     * <li>id macroprocesso, processo, sottoprocesso</li>
     * <li>id rilevazione</li>
     * <li>stessa data e ora per tutte le risposte</li></ul></p>
     * <p>Per ogni intervista, utilizza un ItemBean per memorizzare gli id
     * degli oggetti correlati all'intervista; quindi utilizza tali id dell'item
     * per estrarre, a partire dall'id in questione, il relativo oggetto completo,
     * che memorizza nell'apposito bean per l'intervista (InterviewBean).<br />
     * Infine, restituisce la lista di InterviewBean.</p> 
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;InterviewBean&gt;</code> - la lista di interviste trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<InterviewBean> getInterviewsBySurvey(PersonBean user,
                                                          CodeBean survey)
                                                   throws WebStorageException {
        PreparedStatement pst = null;
        ResultSet rs, rs1, rs2, rs3, rs4, rs5, rs6, rs7 = null;
        ItemBean item = null;
        InterviewBean interview = null;
        AbstractList<InterviewBean> interviews = new ArrayList<>();
        Vector<DepartmentBean> vS2child = null;
        Vector<DepartmentBean> vS3child = null;
        Vector<DepartmentBean> vS4child = null;
        AbstractList<ProcessBean> vMchild = null;
        AbstractList<ProcessBean> vPchild = null;
        // Resource 'con' implements AutoCloseable interface, so we can use try-with-resource...
        try (Connection con = rol_manager.getConnection()) {
            // TODO: Controllare se user è superuser
            try {
                // Prepara l'estrazione delle interviste, da arricchire in dettagli
                pst = con.prepareStatement(GET_INTERVIEWS);
                pst.clearParameters();
                pst.setInt(1, survey.getId());
                pst.setInt(2, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Crea una intervista raffinata vuota
                    interview = new InterviewBean();
                    // Crea una intervista grezza vuota
                    item = new ItemBean();
                    // Valorizza quest'ultima col contenuto della query
                    BeanUtil.populate(item, rs);
                    /* === Ricerca della struttura intervistata === */
                    String queryL1 = getQueryStructureBySurvey(survey.getId(), BEAN_DEFAULT_ID, BEAN_DEFAULT_ID, BEAN_DEFAULT_ID, item.getCod1());
                    // Controlla la significatività della query
                    if (!queryL1.equals(DASH)) {
                        // Cerca gli estremi della struttura di I livello
                        pst = null;
                        pst = con.prepareStatement(queryL1);
                        pst.clearParameters();
                        rs1 = pst.executeQuery();
                        // Punta alla struttura L1
                        if (rs1.next()) {
                            // Prepara la struttura L1
                            DepartmentBean s1 = new DepartmentBean();
                            // Valorizza la struttura L1
                            BeanUtil.populate(s1, rs1);
                            // Ne cerca i figli
                            vS2child = new Vector<>();
                            pst = null;
                            pst = con.prepareStatement(getQueryStructureBySurvey(survey.getId(), BEAN_DEFAULT_ID, BEAN_DEFAULT_ID, item.getCod2(), item.getCod1()));
                            pst.clearParameters();
                            rs2 = pst.executeQuery();
                            // Punta alla struttura L2
                            if (rs2.next()) {
                                // Prepara la struttura L2
                                DepartmentBean s2 = new DepartmentBean();
                                // Valorizza la struttura L2
                                BeanUtil.populate(s2, rs2);
                                // Ne cerca i figli
                                vS3child = new Vector<>();
                                pst = null;
                                pst = con.prepareStatement(getQueryStructureBySurvey(survey.getId(), BEAN_DEFAULT_ID, item.getCod3(), item.getCod2(), item.getCod1()));
                                pst.clearParameters();
                                rs3 = pst.executeQuery();
                                // Punta alla struttura L3
                                if (rs3.next()) {
                                    // Prepara la struttura L3
                                    DepartmentBean s3 = new DepartmentBean();
                                    // Valorizza la struttura L3
                                    BeanUtil.populate(s3, rs3);
                                    // Ne cerca i figli 
                                    vS4child = new Vector<>();
                                    pst = null;
                                    pst = con.prepareStatement(getQueryStructureBySurvey(survey.getId(), item.getCod4(), item.getCod3(), item.getCod2(), item.getCod1()));
                                    pst.clearParameters();
                                    rs4 = pst.executeQuery();
                                    // Punta alla struttura L4
                                    if (rs4.next()) {
                                        // Prepara la struttura L4
                                        DepartmentBean s4 = new DepartmentBean();
                                        // Valorizza la struttura L4
                                        BeanUtil.populate(s4, rs4);
                                        // Valorizza il padre di L4
                                        s4.setPadre(s3);
                                        // Aggiunge L4 alla lista di figlie di L3
                                        vS4child.add(s4);
                                        // Aggiunge le figlie (sempre una sola) a L3
                                        s3.setFiglie(vS4child);
                                    }
                                    // Valorizza il padre di L3
                                    s3.setPadre(s2);
                                    // Aggiunge L3 alla lista di figlie di L2
                                    vS3child.add(s3);
                                    // Aggiunge le figlie (sempre una sola) a L2
                                    s2.setFiglie(vS3child);
                                }
                                // Valorizza il padre di L2
                                s2.setPadre(s1);
                                // Aggiunge L2 alla lista di figlie di L1
                                vS2child.add(s2);
                                // Aggiunge le figlie (sempre una sola) a L1
                                s1.setFiglie(vS2child);
                            }
                            interview.setStruttura(s1);
                        }
                        // Che sia presente una struttura L1 è un'assunzione forte, ma non eccessiva
                    }
                    /* === Ricerca del processo anticorruttivo sondato === */
                    // Casting from float to int
                    int idM = (int) item.getValue1();
                    int idP = (int) item.getValue2();
                    int idS = (int) item.getValue3();
                    // MAT means "Macroprocesso Anticorruzione Trasparenza"
                    String queryMAT = getQueryProcessBySurvey(survey.getId(), BEAN_DEFAULT_ID, BEAN_DEFAULT_ID, idM);
                    // Controlla la significatività della query
                    if (!queryMAT.equals(DASH)) {
                        // Cerca gli estremi del macroprocesso
                        pst = null;
                        pst = con.prepareStatement(queryMAT);
                        pst.clearParameters();
                        rs5 = pst.executeQuery();
                        // Punta al macroprocesso censito a fini anticorruttivi
                        if (rs5.next()) {
                            // Prepara il macroprocesso
                            ProcessBean m = new ProcessBean();
                            // Valorizza il macroprocesso
                            BeanUtil.populate(m, rs5);
                            // Ne cerca i figli
                            vMchild = new Vector<>();
                            pst = null;
                            pst = con.prepareStatement(getQueryProcessBySurvey(survey.getId(), BEAN_DEFAULT_ID, idP, idM));
                            pst.clearParameters();
                            rs6 = pst.executeQuery();
                            // Punta al processo censito a fini anticorruttivi
                            if (rs6.next()) {
                                // Prepara il processo
                                ProcessBean p = new ProcessBean();
                                // Valorizza il processo
                                BeanUtil.populate(p, rs6);
                                // Ne cerca i figli
                                vPchild = new Vector<>();
                                pst = null;
                                pst = con.prepareStatement(getQueryProcessBySurvey(survey.getId(), idS, idP, idM));
                                pst.clearParameters();
                                rs7 = pst.executeQuery();
                                // Punta al sottoprocesso censito a fini anticorruttivi
                                if (rs7.next()) {
                                    // Prepara il sottoprocesso
                                    ProcessBean s = new ProcessBean();
                                    // Valorizza il sottoprocesso
                                    BeanUtil.populate(s, rs7);
                                    // Aggiunge il sottoprocesso alla lista di figlie del processo
                                    vPchild.add(s);
                                    // Aggiunge le figlie (sempre una sola) al processo
                                    p.setProcessi(vPchild);
                                }
                                // Aggiunge il processo alla lista di figlie del macroprocesso
                                vMchild.add(p);
                                // Aggiunge le figlie (sempre una sola) al macroprocesso
                                m.setProcessi(vMchild);
                            }
                            interview.setProcesso(m);
                        }
                        // Che sia presente un macroprocesso è un'assunzione forte, ma non eccessiva
                    }
                    // Propaga data di ultima modifica
                    interview.setDataUltimaModifica(Utils.format(item.getCodice(), DATA_SQL_PATTERN, DATA_SQL_PATTERN));
                    // Propaga ora di ultima modifica
                    Time t = Utils.format(item.getExtraInfo(), TIME_SQL_PATTERN);
                    interview.setOraUltimaModifica(t);
                    // Propaga il codice rilevazione nel contesto della quale è stata fatta l'intervista
                    interview.setDescrizione(item.getLabelWeb());
                    // Aggiunge l'intervista valorizzata alla lista di interviste trovate
                    interviews.add(interview);
                }
                // Closes the statement
                pst.close();
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<InterviewBean>) interviews;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione delle risposte.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (CommandException ce) {
                String msg = FOR_NAME + "Probabile problema nel metodo di utilita\' di conversione delle date.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + ce.getMessage(), ce);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nella query SQL o nella chiusura dello statement.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally { // ...still...
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutti i rischi corruttivi
     * censiti nel contesto di una data rilevazione, oppure tutti i rischi
     * corruttivi trovati indipendentemente dalla rilevazione, in funzione del
     * valore dei parametri.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param getAll    valore convenzionale; se vale -1 comporta il recupero di tutti i rischi, indipendentemente dall'id della rilevazione
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;RiskBean&gt;</code> - un vettore ordinato di RiskBean, che rappresentano i rischi corruttivi trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<RiskBean> getRisks(PersonBean user, 
                                        int getAll, 
                                        CodeBean survey)
                                 throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<RiskBean> risks = new ArrayList<>();
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_RISKS);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                pst.setInt(++nextParam, getAll);
                rs = pst.executeQuery();
                // Punta al rischio
                while (rs.next()) {
                    // Prepara il rischio
                    RiskBean risk = new RiskBean();
                    // Valorizza il rischio
                    BeanUtil.populate(risk, rs);
                    // Aggiunge il rischio alla lista dei rischi
                    risks.add(risk);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<RiskBean>) risks;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione dei rischi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "RiskBean non valorizzato; problema nella query dei rischi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un oggetto corrispondente ad un rischio corruttivo
     * censito nel contesto di una data rilevazione, i cui identificativi
     * accetta come argomenti.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idRisk    identificativo del rischio corruttivo 
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>RiskBean</code> - un RiskBean, che rappresenta il rischio corruttivo trovato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public RiskBean getRisk(PersonBean user, 
                            int idRisk, 
                            CodeBean survey)
                     throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            RiskBean risk = null;
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_RISK);
                pst.clearParameters();
                pst.setInt(++nextParam, idRisk);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Punta al rischio
                if (rs.next()) {
                    // Prepara il rischio
                    risk = new RiskBean();
                    // Valorizza il rischio
                    BeanUtil.populate(risk, rs);
                    // Recupera i processi del rischio
                    risk.setProcessi(getProcessByRisk(user, risk, survey));
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return risk;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione del singolo rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "RiskBean non valorizzato; problema nella query del singolo rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutti i rischi corruttivi
     * collegati ad un dato processo o sottoprocesso e censiti nel contesto 
     * di una data rilevazione.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param process   oggetto contenente i dati del processo o del sottoprocesso
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;RiskBean&gt;</code> - un vettore ordinato di RiskBean, che rappresentano i rischi corruttivi trovati per il sotto/processo dato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<RiskBean> getRisksByProcess(PersonBean user, 
                                                 ProcessBean process, 
                                                 CodeBean survey)
                                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2 = null;
            AbstractList<RiskBean> risks = new ArrayList<>();
            AbstractList<CodeBean> factors = null;
            AbstractList<MeasureBean> measures = null;
            List<String> measuresCodes = new ArrayList<>();
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                String query = (process.getLivello() == ELEMENT_LEV_2 ? GET_RISK_BY_PROCESS : GET_RISK_BY_SUB);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, process.getId());
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Punta al rischio
                while (rs.next()) {
                    // Prepara il rischio
                    RiskBean risk = new RiskBean();
                    // Valorizza il rischio
                    BeanUtil.populate(risk, rs);
                    /* Recupera i fattori abilitanti collegati al rischio corrente */
                    nextParam = NOTHING;
                    pst = null;
                    // TODO: Gestire il caso dei sottoprocessi (al momento non ci sono)
                    pst = con.prepareStatement(GET_FACTORS_BY_RISK_AND_PROCESS);
                    pst.clearParameters();
                    pst.setInt(++nextParam, process.getId());
                    pst.setInt(++nextParam, risk.getId());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    // Prepara lista di fattori per il rischio corrente
                    factors = new ArrayList<>();
                    // Carica la lista
                    while (rs1.next()) {
                        // Prepara il fattore
                        CodeBean fat = new CodeBean();
                        // Valorizza il fattore
                        BeanUtil.populate(fat, rs1);
                        // Aggiunge il fattore alla lista
                        factors.add(fat);
                    }
                    // Aggiunge la lista di fattori al rischio
                    risk.setFattori(factors);
                    /* Recupera le misure preventive collegate al rischio corrente */
                    nextParam = NOTHING;
                    pst = null;
                    // TODO: Gestire il caso dei sottoprocessi (nel caso in cui ci saranno)
                    String getAll = VOID_SQL_STRING;
                    pst = con.prepareStatement(getMeasureByRiskAndProcess(String.valueOf(risk.getId()), String.valueOf(process.getId()), String.valueOf(survey.getId()), getAll, GET_ALL_BY_CLAUSE));
                    pst.clearParameters();
                    rs2 = pst.executeQuery();
                    // Prepara lista di misure previste per il rischio corrente
                    measures = new ArrayList<>();
                    // Carica la lista
                    while (rs2.next()) {
                        // Prepara la misura di calmierazione del rischio
                        MeasureBean mes = new MeasureBean();
                        // Valorizza la misura
                        BeanUtil.populate(mes, rs2);
                        // Il carattere si puo' ricavare dal codice:
                        String measureCode = mes.getCodice();
                        // Nel codice della misura è iscritto il codice del carattere della misura stessa
                        String charCode = measureCode.substring(measureCode.indexOf(DOT) + ELEMENT_LEV_1, measureCode.lastIndexOf(DOT));
                        // Prepara il contenitore per il carattere della misura
                        CodeBean character = ConfigManager.getMeasureCharacters().get(charCode);
                        // Imposta il carattere
                        mes.setCarattere(character);
                        // Aggiunge il codice alla lista dei codici delle misure previste
                        measuresCodes.add(measureCode);
                        // Aggiunge la misura alla lista
                        measures.add(mes);
                    }
                    // Aggiunge la lista di misure al rischio
                    risk.setMisure(measures);
                    // Finalmente, aggiunge il rischio alla lista dei rischi
                    risks.add(risk);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<RiskBean>) risks;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione dei rischi per processi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "RiskBean non valorizzato; problema nella query dei rischi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutti i processi (livello 2)
     * collegati ad un dato rischio corruttivo il cui identificativo viene
     * accettato come argomento, e censiti nel contesto di una data rilevazione.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param risk      oggetto contenente i dati del rischio
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;RiskBean&gt;</code> - un vettore ordinato di RiskBean, che rappresentano i rischi corruttivi trovati per il sotto/processo dato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ProcessBean> getProcessByRisk(PersonBean user, 
                                                   RiskBean risk, 
                                                   CodeBean survey)
                                            throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1 = null;
            AbstractList<ProcessBean> pats = new ArrayList<>();
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                //String query = (process.getLivello() == ELEMENT_LEV_2 ? GET_PROCESS_AT_BY_RISK : GET_SUB_BY_RISK);
                pst = con.prepareStatement(GET_PROCESS_AT_BY_RISK);
                pst.clearParameters();
                pst.setInt(++nextParam, risk.getId());
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Punta al rischio
                while (rs.next()) {
                    // Prepara il processo
                    ProcessBean pat = new ProcessBean();
                    // Valorizza il processo
                    BeanUtil.populate(pat, rs);
                    /* == Recupera il macroprocesso_at padre == */
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_MACRO_AT_BY_CHILD);
                    pst.clearParameters();
                    pst.setInt(++nextParam, pat.getId());
                    pst.setInt(++nextParam,survey.getId());
                    rs1 = pst.executeQuery();
                    // Punta al padre (se c'è, è solo uno!)
                    if (rs1.next()) {
                        // Prepara il padre
                        ProcessBean mat = new ProcessBean();
                        // Valorizza il padre
                        BeanUtil.populate(mat, rs1);
                        // Aggiunge il padre al figlio
                        pat.setPadre(mat);
                    }
                    // Aggiunge il processo alla lista dei processi trovati
                    pats.add(pat);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<ProcessBean>) pats;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione dei processi appartenenti a rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "ProcessBean non valorizzato; problema nella query dei processi di rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce il numero di processi o sottoprocessi associati ad un
     * dato rischio corruttivo, oppure zero se non ce ne sono.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>int</code> - il totale delle associazioni processo corrente/rischio corrente
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public int getRiskProcess(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params)
                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            // Variabili per l'accesso ai dati
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            int count = NOTHING;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri dei processi scelti dall'utente per l'associazione al rischio
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> risk = params.get(PART_INSERT_RISK_PROCESS);
            try {
                // TODO: Controllare se user è superuser
                String query = (!proc.get("liv3").equals(VOID_STRING) ? GET_RISK_SUBPROCESS : GET_RISK_PROCESS);
                String procCode = (!proc.get("liv3").equals(VOID_STRING) ? proc.get("liv3") : proc.get("liv2"));
                String procId = procCode.contains(DOT) ? procCode.substring(NOTHING, procCode.indexOf(DOT)) : procCode;
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, Integer.parseInt(procId));
                pst.setInt(++nextParam, Integer.parseInt(risk.get("risk")));
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                rs = pst.executeQuery();
                if (rs.next()) {
                    count = rs.getInt(1);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return count;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "ProcessBean non valorizzato; problema nella query dei processi di rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un oggetto corrispondente ad un processo censito 
     * a fini anticorruttivi, il cui identificativo accetta come argomento.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idP       identificativo del processo organizzativo censito dall'anticorruzione 
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ProcessBean</code> - il ProcessBean rappresentante il processo anticorruttivo trovato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings("static-method")
    public ProcessBean getProcessById(PersonBean user, 
                                      int idP, 
                                      CodeBean survey)
                               throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1 = null;
            ProcessBean pat = null;
            int nextParam = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_PROCESS_AT_BY_ID);
                pst.clearParameters();
                pst.setInt(++nextParam, idP);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Punta al processo
                if (rs.next()) {
                    // Prepara il processo
                    pat = new ProcessBean();
                    // Valorizza il processo
                    BeanUtil.populate(pat, rs);
                    // Recupera il padre del processo trovato
                    pst = null;
                    pst = con.prepareStatement(GET_MACRO_AT_BY_CHILD);
                    pst.clearParameters();
                    pst.setInt(1, pat.getId());
                    pst.setInt(2,survey.getId());
                    rs1 = pst.executeQuery();
                    // Punta al padre (se c'è, è solo uno!)
                    if (rs1.next()) {
                        // Prepara il padre
                        ProcessBean mat = new ProcessBean();
                        // Valorizza il padre
                        BeanUtil.populate(mat, rs1);
                        // Aggiunge il padre al figlio
                        pat.setPadre(mat);
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return pat;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione del singolo processo_at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "RiskBean non valorizzato; problema nella query del singolo processo_at.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutti i fattori abilitanti
     * censiti indipendentemente dalla rilevazione.
     * Quest'ultimo parametro, che &egrave; "gratis", viene passato 
     * "just in case", qualora si decidesse, in secondo tempo, di storicizzare 
     * quest'entit&agrave; forte <code>(fattore_abilitante)</code>.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - un vettore ordinato di CodeBean, che rappresentano i fattori abilitanti trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<CodeBean> getFactors(PersonBean user, 
                                          CodeBean survey)
                                   throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<CodeBean> factors = new ArrayList<>();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_FACTORS);
                pst.clearParameters();
                rs = pst.executeQuery();
                // Punta al fattore
                while (rs.next()) {
                    // Prepara il fattore
                    CodeBean fat = new CodeBean();
                    // Valorizza il fattore
                    BeanUtil.populate(fat, rs);
                    // Aggiunge il fattore alla lista dei fattori
                    factors.add(fat);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<CodeBean>) factors;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "RiskBean non valorizzato; problema nella query dei rischi.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce il numero di associazioni ternarie gi&agrave; esistenti per
     * <ul>
     * <li>un dato rischio corruttivo,</li> 
     * <li>un dato processo</li>
     * <li>e un dato fattore abilitante</li></ul> 
     * oppure zero se non ce ne sono.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>int</code> - il totale delle associazioni processo corrente/rischio corrente/fattore corrente
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public int getFactorRiskProcess(PersonBean user, 
                                    HashMap<String, LinkedHashMap<String, String>> params)
                             throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            // Variabili per l'accesso ai dati
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            int count = NOTHING;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri dei processi scelti dall'utente per l'associazione al rischio
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente l'identificativo del rischio e del fattore
            LinkedHashMap<String, String> risk = params.get(PART_INSERT_F_R_P);
            try {
                // TODO: Controllare se user è superuser
                String query = GET_FACTOR_RISK_PROCESS; // TODO: Controllare il livello del processo
                pst = con.prepareStatement(query);
                pst.clearParameters();
                pst.setInt(++nextParam, Integer.parseInt(risk.get("proc")));
                pst.setInt(++nextParam, Integer.parseInt(risk.get("risk")));
                pst.setInt(++nextParam, Integer.parseInt(risk.get("fact")));
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                rs = pst.executeQuery();
                if (rs.next()) {
                    count = rs.getInt(1);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return count;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "ProcessBean non valorizzato; problema nella query dei processi di rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    

    /**
     * <p>Restituisce tutti i valori gi&agrave; pre-calcolati per tutti gli 
     * indicatori relativi a tutti i processi nel contesto di una data
     * rilevazione.<br /> 
     * Effettua diversi rimaneggiamenti sui dati estratti una sola
     * volta nell'ottica di limitare al massimo il numero di accessi 
     * al disco (ovvero delle letture da db).<br />
     * I valori recuperati da database sono stati memorizzati 
     * in base a un pre-calcolo (caching).</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param mats      struttura contenente tutti i macroprocessi - e processi figli - privi di indicatori di rischio 
     * @param survey    oggetto contenente i dati della rilevazione
     * @param muffler   un intero da sottrarre ai valori effettivi degli indicatori (per non alterare i valori, passare il valore 0)
     * @return <code>ArrayList&lt;ProcessBean&gt;</code> - struttura contenente tutti i macroprocessi con al loro interno i processi figli, ciascuno corredato dei propri indicatori di rischio 
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ProcessBean> getIndicatorValues(PersonBean user, 
                                                     final ArrayList<ProcessBean> mats,
                                                     CodeBean survey,
                                                     int muffler)
                                              throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<ProcessBean> macro = (ArrayList<ProcessBean>) mats.clone();
            AbstractList<ProcessBean> processi = new ArrayList<>();
            ArrayList<ItemBean> tuple = new ArrayList<>();
            ArrayList<ItemBean> processIndicators = null;
            LinkedHashMap<Integer, ArrayList<ItemBean>> tupleAsMap = new LinkedHashMap<>();
            LinkedHashMap<String, InterviewBean> indicators = null;
            int nextParam = NOTHING;
            int index = NOTHING;
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_INDICATOR_PAT);
                pst.clearParameters();
                pst.setInt(++nextParam, muffler);
                pst.setInt(++nextParam, muffler);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                // Ottiene le tuple indicizzate per identificativo di processo
                while (rs.next()) {
                    // Prepara l'oggetto generico per contenere la tupla
                    ItemBean row = new ItemBean();
                    // Valorizza l'oggetto
                    BeanUtil.populate(row, rs);
                    // Lo aggiunge all'array
                    tuple.add(row);
                }
                // Deve indicizzare gli indicatori recuperati per processo
                while (index < tuple.size()) {
                    // Recupera la riga
                    ItemBean row = tuple.get(index);
                    // Recupera l'identificativo del processo corrente e lo incapsula in un Wrapper
                    Integer patIdAsInteger = new Integer(row.getCod1());
                    // Prepara struttura vettoriale per contenere indicatori relativi a processo at
                    processIndicators = new ArrayList<>();
                    // Aggiunge il primo indicatore perché certamente va aggiunto
                    processIndicators.add(row);
                    // Incrementa conseguentemente l'indice
                    index++;
                    // Prepara un contatore che non vale 0 ma 1 perché uno è già stato aggiunto
                    int added = ELEMENT_LEV_1;
                    // Recupera numero indicatori per il processo corrente
                    int totIndPat = row.getCod3();
                    // Il numero di tuple associate al processo deve corrispondere al numero di indicatori
                    while (added < totIndPat) {
                        row = tuple.get(index);
                        processIndicators.add(row);
                        index++;
                        added++;
                    }
                    // Indicizza ogni sottoinsieme di tuple per id di processo at
                    tupleAsMap.put(patIdAsInteger, processIndicators);
                }
                // Deve trasformare le tuple destrutturate in oggetti con attributi valorizzati
                for (int i = 0; i < mats.size(); i++) {
                    // Recupera il macroprocesso
                    ProcessBean mat = mats.get(i);
                    // Prepara la struttura
                    processi = new ArrayList<>();
                    // Assume che non ci sia necessità di aggiornamento
                    boolean update = false;
                    // Recupera i suoi processi
                    for (int j = 0; j < mat.getProcessi().size(); j++) {
                        // Processo corrente
                        ProcessBean pat = mat.getProcessi().get(j);
                        // I like the Explicit un/boxing
                        Integer patIdAsInteger = Integer.valueOf(pat.getId());
                        // Se per il processo corrente sono presenti indicatori
                        if (tupleAsMap.containsKey(patIdAsInteger)) {
                            // C'è necessità di aggiornamento
                            update = true;
                            // Prepara la lista di indicatori
                            indicators = new LinkedHashMap<>();
                            // Recupera le tuple contenenti gli indicatori per il processo 
                            ArrayList<ItemBean> items = tupleAsMap.get(patIdAsInteger);
                            // Cicla sulle tuple
                            for (ItemBean item : items) {
                                // Crea un oggetto per contenere l'indicatore
                                InterviewBean value = new InterviewBean();
                                // P.es.  nome = codice = 'P1'
                                value.setNome(item.getCodice());
                                // P.es.  descrizione = extraInfo = TABLE_NAME.indicatore.nome = 'Livello di interesse esterno'
                                value.setDescrizione(item.getExtraInfo());
                                // Controllo sul valore del rischio (non determinabile = -1)
                                String result = (item.getValue1AsInt() < NOTHING) ? ERR : LIVELLI_RISCHIO[item.getValue1AsInt()];
                                // P.es.  informativa = result = LIVELLI_RISCHIO[2] = 'MEDIO'
                                value.setInformativa(result);
                                // P.es.  note = informativa = "Il processo è mediamente esposto a rischio corruttivo in quanto coinvolge molteplici soggetti, anche esterni all’ateneo."
                                value.setNote(item.getInformativa());
                                // Campi di servizio
                                value.setOrdinale(item.getOrdinale());
                                value.setDataUltimaModifica(Utils.format(item.getExtraInfo1()));
                                value.setOraUltimaModifica(Utils.format(item.getExtraInfo2(), TIME_SQL_PATTERN));
                                // TODO: COMPLETARE aggiungendo il tipo indicatore al processo
                                value.setProcesso(pat);
                                // Indicizza l'indicatore per codice
                                indicators.put(item.getCodice(), value);
                            }
                            // Setta gli indicatori nel processo corrente
                            pat.setIndicatori(indicators);
                        }
                        // Aggiunge il processo completo di indicatori
                        processi.add(pat);
                    }
                    // Se ci sono indicatori, aggiorna il macroprocesso
                    if (update) {
                        mat.setProcessi(processi);
                    }
                    // Aggiorna l'elenco
                    macro.set(i, mat);
                    // Tentativo di liberare memoria una volta finito
                    processi = null;
                }
                /* 
                 *                     // Prepara l'indicatore
                    InterviewBean ind = new InterviewBean();
                    // Trasforma i valori generici in attributi di oggetto
                    ind.set
                    // Aggiunge l'indicatore valorizzato alla lista
                    indicators.add(ind);
                 */
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<ProcessBean>) macro;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (CommandException ce) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + ce.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, ce);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nella query dei valori precalcolati degli indicatori di rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    /**
     * <p>Restituisce gli estremi del PxI di un processo di dato id,
     * il cui identificativo viene passato come parametro e di una data
     * rilevazione, il cui identificativo viene passato come parametro.
     * Quantunque le tuple restuite dalla query siano molteplici, 
     * restituisce un oggetto unico (e non una lista di oggetti)
     * perch&eacute; appiattisce su questo i dati di tutte le tuple.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param idP       identificativo di processo censito a fini anticorruttivi
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>InterviewBean</code> - oggetto contenente gli estremi dell'indicatore cercato
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ItemBean getIndicatorPI(PersonBean user,
                                   int idP,
                                   CodeBean survey)
                            throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ItemBean indicator = new ItemBean();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_INDICATOR_PXI_BY_PROCESS);
                pst.clearParameters();
                pst.setInt(++nextParam, idP);
                pst.setInt(++nextParam, survey.getId());
                pst.setInt(++nextParam, idP);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Valorizza l'indicatore
                    BeanUtil.populate(indicator, rs);
                    // Ottiene il valore nominale (p.es. "ALTO" non 3)
                    indicator.setLabelWeb(LIVELLI_RISCHIO[indicator.getLivello()]);
                    // Se la tupla è 'P' salva la data in 'PxI' perché non influenzata dall' aggiornamento della nota
                    if (indicator.getNome().equalsIgnoreCase(P)) {
                        indicator.setExtraInfo4(indicator.getExtraInfo1());
                    }
                    // Salva il codice processo
                    indicator.setCod1(idP);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return indicator;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Indicatore non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    /**
     * <p>Restituisce una mappa con order insertion 
     * avente in chiave il Wrapper dell'identificativo di processo 
     * e come valore un ItemBean contenente gli estremi dell'indicatore PxI, 
     * comprese, soprattutto, le note al giudizio sintetico.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param survey    oggetto contenente i dati della rilevazione
     * @return <code>LinkedHashMap&lt;Integer, ItemBean&gt;</code> - dictionary contenente gli indicatori indicizzati per identificativi dei processi
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public LinkedHashMap<Integer, ItemBean> getIndicatorNotes(PersonBean user,
                                                              CodeBean survey)
                                                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            ItemBean indicator = null;
            LinkedHashMap<Integer, ItemBean> indicatorByProcess = new LinkedHashMap<>();
            try {
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(GET_NOTES_PXI);
                pst.clearParameters();
                pst.setInt(1, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara l'oggetto per l'indicatore
                    indicator = new ItemBean();
                    // Valorizza l'indicatore
                    BeanUtil.populate(indicator, rs);
                    // Ottiene il valore nominale (p.es. "ALTO" non 3)
                    indicatorByProcess.put(Integer.valueOf(indicator.getCod1()), indicator);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return indicatorByProcess;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Indicatore non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutte le tipologie di misura
     * di prevenzione/mitigazione del rischio corruttivo.<br />
     * Non si considera l'utente loggato in quanto questa informazione
     * pu&ograve; essere considerata visibile a tutte le tipologie di utenti.
     * Inoltre, baipassando l'utente loggato, questi dati possono essere
     * acquisiti ancor prima che l'utente si logghi, quindi a livello di
     * applicazione (quando il server viene caricato) &ndash; cosa utile
     * per poter caricare staticamente in memoria le tuple corrispondenti, quindi 
     * evitare di dover rifare da pi&uacute; punti la stessa query.</p>
     *
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - un vettore ordinato di CodeBean, che rappresentano le tipologie di misura trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<CodeBean> getMeasureTypes()
                                        throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<CodeBean> measureTypes = new ArrayList<>();
            try {
                pst = con.prepareStatement(GET_MEASURE_TYPES);
                pst.clearParameters();
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara il tipo
                    CodeBean type = new CodeBean();
                    // Valorizza il tipo
                    BeanUtil.populate(type, rs);
                    // Aggiunge il tipo alla lista
                    measureTypes.add(type);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<CodeBean>) measureTypes;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente i possibili caratteri delle misure
     * di prevenzione/mitigazione del rischio corruttivo.<br />
     * Non si prende in considerazione l'utente loggato in quanto 
     * questa informazione pu&ograve; essere considerata visibile 
     * a tutte le tipologie di utenti (anche perch&eacute; anche se
     * sai quali sono i caratteri delle misure ma non sai quali sono
     * le misure, a che serve questa informazione?).</p>
     *
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - un vettore ordinato di CodeBean, che rappresentano i caratteri di misura trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<CodeBean> getMeasureCharacters()
                                             throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<CodeBean> measureCharacters = new ArrayList<>();
            try {
                pst = con.prepareStatement(GET_MEASURE_CHARACTERS);
                pst.clearParameters();
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara il bean
                    CodeBean type = new CodeBean();
                    // Valorizza il bean
                    BeanUtil.populate(type, rs);
                    // Aggiunge il bean alla lista
                    measureCharacters.add(type);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<CodeBean>) measureCharacters;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Data una rilevazione, restituisce un elenco di misure di prevenzione 
     * trovate, oppure una specifica misura, in funzione dei parametri ricevuti.<br />
     * In particolare: <dl>
     * <dt>se si passa il codice della misura sul II parametro e 0 sul III parametro </dt>
     * <dd>restituisce una lista vettoriale contenente come unico elemento 
     * la misura avente il codice ricevuto (se esiste), 
     * oppure una lista vuota (se non esiste)</dd>
     * <dt>se si passa una stringa SQL vuota sul II parametro e -1 sul III parametro</dt>
     * <dd>restituisce l'elenco completo delle misure di prevenzione trovate nella rilevazione passata sul IV parametro</dd>
     * <dt>se si passa UNIX_EPOCH (1° gennaio 1970) o una data molto vecchia sul 4° parametro</dt>
     * <dd>restituisce tutte le misure di mitigazione; altrimenti, restituisce solo le misure con data scadenza successiva (strettamente maggiore) della data passata</dd> 
     * </dl></p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param code      il codice di una misura cercata oppure una stringa vuota in linguaggio SQL
     * @param getAll    0 oppure -1 a seconda se si voglia rispettivamente ottenere una singola misura oppure tutte
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ArrayList&lt;MeasureBean&gt;</code> - l'elenco di misure cercate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<MeasureBean> getMeasures(PersonBean user,
                                              String code,
                                              int getAll,
                                              CodeBean survey)
                                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2, rs3 = null;
            int nextParam = NOTHING;
            MeasureBean measure = null;
            AbstractList<MeasureBean> measures = new ArrayList<>(); 
            ArrayList<CodeBean> types = null; 
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_MEASURES);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                pst.setString(++nextParam, code);
                pst.setInt(++nextParam, getAll);
                rs = pst.executeQuery();
                while (rs.next()) {
                    measure = new MeasureBean();
                    types = new ArrayList<>();
                    BeanUtil.populate(measure, rs);
                    /* === Carattere === */
                    // Il carattere si puo' ricavare dal codice:
                    String measureCode = measure.getCodice();
                    String charCode = measureCode.substring(measureCode.indexOf(DOT) + 1, measureCode.lastIndexOf(DOT));
                    CodeBean character = ConfigManager.getMeasureCharacters().get(charCode);
                    measure.setCarattere(character);
                    /* === Tipologie === */
                    // Le tipologie invece si devono ricavare tramite una query
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_MEASURE_TYPE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        // Crea una tipologia vuota
                        CodeBean type = new CodeBean();
                        // Lo valorizza col risultato della query
                        BeanUtil.populate(type, rs1);
                        // La aggiunge alla lista delle tipologie della misura corrente
                        types.add(type);
                    }
                    measure.setTipologie(types);
                    /* === Strutture === */
                    nextParam = NOTHING;
                    pst = null;
                    ArrayList<DepartmentBean> capofila1 = new ArrayList<>();
                    ArrayList<DepartmentBean> capofila2 = new ArrayList<>();
                    ArrayList<DepartmentBean> capofila3 = new ArrayList<>();
                    ArrayList<DepartmentBean> gregarie = new ArrayList<>();
                    pst = con.prepareStatement(GET_STRUCTS_BY_MEASURE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setString(++nextParam, String.valueOf(PER_CENT));
                    pst.setInt(++nextParam, survey.getId());
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Crea una struttura generica
                        ItemBean st = new ItemBean();
                        // La valorizza col risultato della query
                        BeanUtil.populate(st, rs2);
                        // Trasforma la capofila/gregaria da ItemBean a DepartmentBean
                        DepartmentBean struttura = measure.getStruttura(st);
                        // Smista le strutture trovate
                        if (st.getExtraInfo().equals(CP1)) {
                            // Trasforma la capofila da DepartmentBean a ArrayList
                            capofila1 = measure.getCapofila(struttura);
                        } else if (st.getExtraInfo().equals(CP2)) {
                            capofila2 = measure.getCapofila(struttura);
                        } else if (st.getExtraInfo().equals(CP3)) {
                            capofila3 = measure.getCapofila(struttura);
                        } else if (st.getExtraInfo().equals(GR)) {
                            gregarie.add(struttura);
                        } else {
                            String msg = FOR_NAME + "Si e\' verificato un problema nel recupero del ruolo di una struttura.\n";
                            LOG.severe(msg);
                            throw new WebStorageException(msg);
                        }
                    }
                    /* === Strutture capofila 1 L2 multiple | TODO: Ottimizzare === */
                    // Chiusura diretta senza warning
                    try {
                        rs2.close();
                        pst.close();
                    } catch (Exception e) {
                        // Log o gestione silenziosa dell'eccezione durante la chiusura
                        String msg = FOR_NAME + "Si e\' verificato un problema durante la chiusura delle risorse: " + e.getMessage();
                        LOG.severe(msg);
                    }
                    // Se ci sono capofila 1 L2 multiple, deve sostituire la C1L2 trovata
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_STRUCTS_SIZE_BY_MEASURE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setString(++nextParam, CP1);
                    pst.setInt(++nextParam, survey.getId());
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Questo oggetto contiene i dati per determinare la situazione
                        ItemBean count = new ItemBean();
                        BeanUtil.populate(count, rs2);
                        // Controlla se la struttura livello 3 è NULL
                        if (count.getCod3() == NOTHING) {
                            // Se è NOTHING (cioè NULL) esaminiamo il conteggio L2
                            if (count.getCod2() > ELEMENT_LEV_1) {
                                // Se il conteggio L2 è > 1 allora tutte le L2 di L1 sono capofila
                                DepartmentBean c1 = new DepartmentBean();
                                // Quindi, rimuove la capofila1 calcolata in modo erroneo
                                if (capofila1 != null) {
                                    // 1. Svuota la vecchia lista mantenendo lo stesso identico puntatore
                                    capofila1.clear();
                                }
                                // Valorizza l'id di C1L1 (capofila 1 livello 1)
                                c1.setId(count.getCod1());
                                // Ottiene tutte le figlie L2 di C1L1
                                Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c1, survey);
                                // Smista le strutture trovate
                                if (count.getExtraInfo().equals(CP1)) {
                                    // Trasforma le capofila da DepartmentBean a ArrayList
                                    capofila1 = new ArrayList<>(vS2);
                                    // Traccia l'esistenza di capofila L2 multiple
                                    measure.setCapofilaMultiple(true);
                                }
                            }   // <- altrimenti, se non esiste una L3 ma c'è una sola L2, non deve fare niente
                        }   // <- altrimenti, se esiste una struttura di livello 3 non deve fare niente
                    }
                    /* === Strutture capofila 2 L2 multiple | TODO: Ottimizzare === */
                    // Chiusura diretta senza warning
                    try {
                        rs2.close();
                        pst.close();
                    } catch (Exception e) {
                        // Log o gestione silenziosa dell'eccezione durante la chiusura
                        String msg = FOR_NAME + "Si e\' verificato un problema durante la chiusura delle risorse: " + e.getMessage();
                        LOG.severe(msg);
                    }
                    // Se ci sono capofila 2 L2 multiple, deve sostituire la C2L2 trovata
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_STRUCTS_SIZE_BY_MEASURE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setString(++nextParam, CP2);
                    pst.setInt(++nextParam, survey.getId());
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Questo oggetto contiene i dati per determinare la situazione
                        ItemBean count = new ItemBean();
                        BeanUtil.populate(count, rs2);
                        // Controlla se la struttura livello 3 è NULL
                        if (count.getCod3() == NOTHING) {
                            // Se è NOTHING (cioè NULL) esaminiamo il conteggio L2
                            if (count.getCod2() > ELEMENT_LEV_1) {
                                // Se il conteggio L2 è > 1 allora tutte le L2 di L1 sono capofila 2
                                DepartmentBean c2 = new DepartmentBean();
                                // Quindi, rimuove la capofila2 calcolata in modo erroneo
                                if (capofila2 != null) {
                                    // 1. Svuota la vecchia lista mantenendo lo stesso identico puntatore
                                    capofila2.clear();
                                }
                                // Valorizza l'id di C2L1 (capofila 2 livello 1)
                                c2.setId(count.getCod1());
                                // Ottiene tutte le figlie L2 di 21L1
                                Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c2, survey);
                                // Smista le strutture trovate
                                if (count.getExtraInfo().equals(CP2)) {
                                    // Trasforma le capofila da DepartmentBean a ArrayList
                                    capofila2 = new ArrayList<>(vS2);
                                    // Traccia l'esistenza di capofila L2 multiple
                                    measure.setCapofila2Multiple(true);
                                }
                            }   // <- altrimenti, se non esiste una L3 ma c'è una sola L2, non deve fare niente
                        }   // <- altrimenti, se esiste una struttura di livello 3 non deve fare niente
                    }
                    /* === Strutture capofila 3 L2 multiple | TODO: Ottimizzare === */
                    // Chiusura diretta senza warning
                    try {
                        rs2.close();
                        pst.close();
                    } catch (Exception e) {
                        // Log o gestione silenziosa dell'eccezione durante la chiusura
                        String msg = FOR_NAME + "Si e\' verificato un problema durante la chiusura delle risorse: " + e.getMessage();
                        LOG.severe(msg);
                    }
                    // Se ci sono capofila 3 L2 multiple, deve sostituire la C3L2 trovata
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_STRUCTS_SIZE_BY_MEASURE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setString(++nextParam, CP3);
                    pst.setInt(++nextParam, survey.getId());
                    rs2 = pst.executeQuery();
                    while (rs2.next()) {
                        // Questo oggetto contiene i dati per determinare la situazione
                        ItemBean count = new ItemBean();
                        BeanUtil.populate(count, rs2);
                        // Controlla se la struttura livello 3 è NULL
                        if (count.getCod3() == NOTHING) {
                            // Se è NOTHING (cioè NULL) esaminiamo il conteggio L2
                            if (count.getCod2() > ELEMENT_LEV_1) {
                                // Se il conteggio L2 è > 1 allora tutte le L2 di L1 sono capofila
                                DepartmentBean c3 = new DepartmentBean();
                                // Quindi, rimuove la capofila3 calcolata in modo erroneo
                                if (capofila3 != null) {
                                    // 1. Svuota la vecchia lista mantenendo lo stesso identico puntatore
                                    capofila3.clear();
                                }
                                // Valorizza l'id di C3L1 (capofila 3 livello 1)
                                c3.setId(count.getCod1());
                                // Ottiene tutte le figlie L2 di C2L1
                                Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c3, survey);
                                // Smista le strutture trovate
                                if (count.getExtraInfo().equals(CP3)) {
                                    // Trasforma le capofila da DepartmentBean a ArrayList
                                    capofila3 = new ArrayList<>(vS2);
                                    // Traccia l'esistenza di capofila L2 multiple
                                    measure.setCapofila3Multiple(true);
                                }
                            }   // <- altrimenti, se non esiste una L3 ma c'è una sola L2, non deve fare niente
                        }   // <- altrimenti, se esiste una struttura di livello 3 non deve fare niente
                    }
                    // Valorizza finalmente le capofila
                    measure.setCapofila(capofila1);
                    measure.setCapofila2(capofila2);
                    measure.setCapofila3(capofila3);
                    measure.setGregarie(gregarie);
                    /* === Fasi di attuazione della misura === */
                    nextParam = NOTHING;
                    pst = null;
                    ArrayList<ActivityBean> fasi = new ArrayList<>();
                    pst = con.prepareStatement(GET_MEASURE_ACTIVITIES);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                    pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                    pst.setInt(++nextParam, survey.getId());
                    rs3 = pst.executeQuery();
                    while (rs3.next()) {
                        // Crea una fase vuota
                        ActivityBean fs = new ActivityBean();
                        // La valorizza col risultato della query
                        BeanUtil.populate(fs, rs3);
                        // Cerca l'indicatore collegato eventualmente alla fase
                        ArrayList<IndicatorBean> inds = getIndicatorsByActivity(user, fs, survey);
                        // Aggiunge l'indicatore alla fase se significativo
                        if (inds != null) {
                            fs.setIndicatori(inds);
                        }
                        // Aggiunge la fase alla lista delle fasi di attuazione
                        fasi.add(fs);
                    }
                    measure.setFasi(fasi);
                    measure.setRilevazione(survey);
                    measures.add(measure);
                }
                // Just to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<MeasureBean>) measures;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nel metodo di recupero misure.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in una conversione in numero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }        
    }
     
    
    /**
     * <p>Dato un codice e una finestra temporale, restituisce 
     * una specifica misura, in funzione dei parametri ricevuti.<br />
     * In particolare: il target di almeno un indicatore deve trovarsi 
     * in una data maggiore o uguale ad after e minore o uguale a before.
     * Se questo vincolo non viene rispettato, la misura viene caricata,
     * ma, nel periodo da after a before, risulta priva di indicatori e misurazioni.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param code      oggetto incapsulante il codice di una misura cercata e l'id della struttura monitorante
     * @param after     estremo inferiore dell'intervallo entro cui deve ricadere il target dell'indicatore per essere estratto
     * @param before    estremo superiore dell'intervallo entro cui deve ricadere il target dell'indicatore per essere estratto
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ArrayList&lt;MeasureBean&gt;</code> - l'elenco di misure cercate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public MeasureBean getMeasure(PersonBean user,
                                  ItemBean code,
                                  java.util.Date after,
                                  java.util.Date before,
                                  CodeBean survey)
                           throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2, rs3 = null;
            int nextParam = NOTHING;
            MeasureBean measure = null; 
            ArrayList<CodeBean> types = null; 
            // TODO: Controllare se user è superuser
            try {
                pst = con.prepareStatement(GET_MEASURES);
                pst.clearParameters();
                pst.setInt(++nextParam, survey.getId());
                pst.setString(++nextParam, code.getNome());
                pst.setInt(++nextParam, NOTHING);
                rs = pst.executeQuery();
                while (rs.next()) {
                    measure = new MeasureBean();
                    types = new ArrayList<>();
                    BeanUtil.populate(measure, rs);
                    /* === Carattere === */
                    // Il carattere si puo' ricavare dal codice:
                    String measureCode = measure.getCodice();
                    String charCode = measureCode.substring(measureCode.indexOf(DOT) + 1, measureCode.lastIndexOf(DOT));
                    CodeBean character = ConfigManager.getMeasureCharacters().get(charCode);
                    measure.setCarattere(character);
                    /* === Tipologie === */
                    // Le tipologie invece si devono ricavare tramite una query
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_MEASURE_TYPE);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        // Crea una tipologia vuota
                        CodeBean type = new CodeBean();
                        // Lo valorizza col risultato della query
                        BeanUtil.populate(type, rs1);
                        // La aggiunge alla lista delle tipologie della misura corrente
                        types.add(type);
                    }
                    measure.setTipologie(types);
                    /* === Strutture === */
                    /* Le strutture non vengono caricate perché generalmente in
                     * questo contesto non sono utili: qualora servissero
                    ** aggiungere qui il recupero, basandosi sull'algoritmo
                    ** che differenzia tra 1 sola capofila L2 ed L2 multiple
                    ** (v. ArrayList<MeasureBean> getMeasures(PersonBean user, String code,int getAll, CodeBean survey)) */
                    DepartmentBean struct = new DepartmentBean();
                    // Carica la struttura per mostrarla in etichetta ma senza verificarne il ruolo (la mette come gregaria)
                    if (code.getCod2() > NOTHING) {
                        struct = getStructure(user, code.getCod2(), ELEMENT_LEV_2, survey.getNome());
                    } else if (code.getCod3() > NOTHING) {
                        struct = getStructure(user, code.getCod3(), ELEMENT_LEV_3, survey.getNome());
                    } else if (code.getCod4() > NOTHING) {
                        struct = getStructure(user, code.getCod4(), ELEMENT_LEV_4, survey.getNome());
                    }
                    ArrayList<DepartmentBean> structs = new ArrayList<>();
                    structs.add(struct);
                    measure.setGregarie(structs);
                    /* === Fasi di attuazione della misura === */
                    nextParam = NOTHING;
                    pst = null;
                    ArrayList<ActivityBean> fasi = new ArrayList<>();
                    pst = con.prepareStatement(GET_MEASURE_ACTIVITIES);
                    pst.clearParameters();
                    pst.setString(++nextParam, measure.getCodice());
                    pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                    pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                    pst.setInt(++nextParam, survey.getId());
                    rs3 = pst.executeQuery();
                    while (rs3.next()) {
                        // Crea una fase vuota
                        ActivityBean fs = new ActivityBean();
                        // La valorizza col risultato della query
                        BeanUtil.populate(fs, rs3);
                        // Cerca l'indicatore collegato eventualmente alla fase
                        IndicatorBean ind = getIndicatorByActivity(user, fs, code, after, before, survey);
                        // Assume che per una fase ci sia al più un indicatore nel lasso di tempo considerato
                        if (ind != null) {
                            // Aggiunge l'indicatore alla fase se significativo
                            fs.setIndicatore(ind);
                        }
                        // Aggiunge la fase alla lista delle fasi di attuazione
                        fasi.add(fs);
                    }
                    measure.setFasi(fasi);
                    measure.setRilevazione(survey);
                }
                // Just to engage the Garbage Collector
                pst = null;
                // Get out
                return measure;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Oggetto non valorizzato; problema nel metodo di recupero misure.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in una conversione in numero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }        
    }
    
    
    /**
     * <p>Restituisce un elenco di rischi, sotto forma di oggetti generici,
     * cui una data misura di prevenzione del rischio corruttivo &egrave;
     * applicata.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param code      il codice di una misura cercata 
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ArrayList&lt;ItemBean&gt;</code> - un vettore ordinato di ItemBean, che rappresentano i rischi trovati
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<ItemBean> getRisksByMeasure(PersonBean user,
                                                 String code,
                                                 CodeBean survey)
                                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<ItemBean> risks = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                int nextParam = NOTHING;
                pst = con.prepareStatement(GET_RISKS_AND_PROCESS_BY_MEASURE);
                pst.clearParameters();
                pst.setString(++nextParam, code);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara il bean
                    ItemBean risk = new ItemBean();
                    // Valorizza il bean
                    BeanUtil.populate(risk, rs);
                    // Aggiunge il bean alla lista
                    risks.add(risk);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<ItemBean>) risks;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutte le misure collegate,
     * tramite la propria tipologia, ad uno o pi&uacute; fattori abilitanti
     * i cui identificativi vengono passati come parametro.
     * Tali fattori abilitanti sono presenti nel rischio corruttivo
     * che il metodo accetta come argomento.</p>
     * 
     * @param user   oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param risk   oggetto contenente i dati del rischio corruttivo
     * @param getAll flag specificante se devono essere recuperate solo le misure non ancora applicate al rischio in argomento (false), oppure tutte quelle collegate ai fattori abilitanti del rischio stesso (true)
     * @param survey oggetto contenente i dati della rilevazione
     * @return <code>ArrayList&lt;MeasureBean&gt;</code> - un vettore ordinato di misure, che rappresentano le misure suggerite per un rischio collegato ad alcuni fattori abilitanti
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<MeasureBean> getMeasuresByFactors(PersonBean user, 
                                                       RiskBean risk,
                                                       boolean getAll,
                                                       CodeBean survey)
                                                throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1 = null;
            AbstractList<MeasureBean> advicedMeasures = new ArrayList<>();
            ArrayList<CodeBean> types = null;
            StringBuffer mesCodes = new StringBuffer();
            String filterCodes = null;
            try {
                // TODO: Controllare se user è superuser
                ArrayList<CodeBean> fattori = (ArrayList<CodeBean>) risk.getFattori();
                ArrayList<MeasureBean> riskMeasures = (ArrayList<MeasureBean>) risk.getMisure();
                int count = NOTHING;
                int boundary = riskMeasures.size() - ELEMENT_LEV_1;
                while (count < riskMeasures.size()) {
                    MeasureBean riskMeasure = riskMeasures.get(count);
                    mesCodes.append("'");
                    mesCodes.append(riskMeasure.getCodice());
                    mesCodes.append("'");
                    if (count < boundary) {
                        mesCodes.append(",");
                    }
                    count++;
                }
                if (getAll || risk.getMisure().isEmpty()) {
                    filterCodes =  VOID_SQL_STRING;
                } else {
                    filterCodes = String.valueOf(mesCodes);
                }
                for (CodeBean fat : fattori) {
                    String query = getMeasuresByFactors(fat.getId(), survey.getId(), filterCodes);
                    pst = con.prepareStatement(query);
                    pst.clearParameters();
                    rs = pst.executeQuery();
                    // Punta alla riga
                    while (rs.next()) {
                        // Prepara la misura
                        MeasureBean ms = new MeasureBean();
                        // Prepara le sue tipologie
                        types = new ArrayList<>();
                        // Valorizza la misura
                        BeanUtil.populate(ms, rs);
                        // Il carattere si puo' ricavare dal codice:
                        String measureCode = ms.getCodice();
                        String charCode = measureCode.substring(measureCode.indexOf(DOT) + 1, measureCode.lastIndexOf(DOT));
                        CodeBean character = ConfigManager.getMeasureCharacters().get(charCode);
                        ms.setCarattere(character);
                        // Le tipologie invece si devono ricavare tramite una query
                        int nextParam = NOTHING;
                        pst = null;
                        pst = con.prepareStatement(GET_MEASURE_TYPE);
                        pst.clearParameters();
                        pst.setString(++nextParam, ms.getCodice());
                        pst.setInt(++nextParam, survey.getId());
                        rs1 = pst.executeQuery();
                        while (rs1.next()) {
                            // Crea una tipologia vuota
                            CodeBean type = new CodeBean();
                            // Lo valorizza col risultato della query
                            BeanUtil.populate(type, rs1);
                            // La aggiunge alla lista delle tipologie della misura corrente
                            types.add(type);
                        }
                        // Setta le tipologie nella misura corrente
                        ms.setTipologie(types);
                        // Aggiunge la rilevazione
                        ms.setRilevazione(survey);
                        // Aggiunge la misura alla lista delle misure suggerite
                        advicedMeasures.add(ms);
                    }
                    pst = null;
                }
                // Get out
                return (ArrayList<MeasureBean>) advicedMeasures;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Attributo obbligatorio non recuperabile; problema nel metodo di estrazione delle misure suggerite.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "ProcessBean non valorizzato; problema nella query delle misure suggerite.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
   
    /**
     * <p>Restituisce <code>vero</code> se una misura in una lista di misure
     * risulta gi&agrave; associata ad un dato rischio nel contesto di un
     * dato processo, <code>falso</code> altrimenti.</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param params    mappa contenente i parametri di navigazione
     * @param list      elenco di misure in cui si vuol controllare l'esistenza di una misura corrente 
     * @return <code>boolean</code> - true se la misura corrente e' presente nell'elendo di misure in argomento, false in caso contrario
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public boolean isMeasureRiskProcess(PersonBean user, 
                                        HashMap<String, LinkedHashMap<String, String>> params,
                                        ArrayList<MeasureBean> list)
                                 throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            // Variabili per l'accesso ai dati
            PreparedStatement pst = null;
            ResultSet rs = null;
            boolean exists = false;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // 
            StringBuffer mesCodes = new StringBuffer();
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> meas = params.get(PART_INSERT_M_R_P);
            try {
                // TODO: Controllare se user è superuser
                // Prepara i parametri
                String procId = meas.get("proc");
                String riskId = meas.get("risk");
                // Indice vettoriale
                int index = NOTHING;
                // Valore per recuperare i parametri
                int count = ELEMENT_LEV_1;
                // Valore di controllo per aggiunta della virgola tra gli elementi 
                boolean previousExists = false;
                // Recupera le misure suggerite
                while (index < list.size()) {
                    //MeasureBean riskMeasure = list.get(count);
                    String key = "adv-" + count;
                    String mesCode = meas.get(key);
                    if (!mesCode.equals(VOID_STRING)) {
                        if (previousExists) {
                            mesCodes.append(",");
                        }
                        mesCodes.append("'");
                        mesCodes.append(mesCode);
                        mesCodes.append("'");
                        previousExists = true;
                    }
                    index++;
                    count++;
                }
                // Recupera la eventuale misura aggiuntiva
                String mesCodeAdd = meas.get("meas");
                // Se ci sono misure aggiuntive
                if (!mesCodeAdd.equals(VOID_STRING)) {
                    if (mesCodes.length() > NOTHING) {
                        mesCodes.append(",");
                    }
                    mesCodes.append("'");
                    mesCodes.append(mesCodeAdd);
                    mesCodes.append("'");
                }
                // Recupera i dati
                String query = getMeasureByRiskAndProcess(riskId, procId, survey.get(PARAM_SURVEY), String.valueOf(mesCodes), NOTHING);
                pst = con.prepareStatement(query);
                pst.clearParameters();
                rs = pst.executeQuery();
                if (rs.next()) {
                   exists = true;
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return exists;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "ProcessBean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce un ArrayList contenente tutte le tipologie di indicatori
     * di monitoraggio.<br />
     * Non si considera l'utente loggato in quanto questa informazione
     * pu&ograve; essere considerata visibile a tutte le tipologie di utenti.
     * Inoltre, baipassando l'utente loggato, questi dati possono essere
     * acquisiti ancor prima che l'utente si logghi, quindi a livello di
     * applicazione (quando il server viene caricato) &ndash; cosa utile
     * per poter caricare staticamente in memoria le tuple corrispondenti, quindi 
     * evitare di dover rifare da pi&uacute; punti la stessa query.</p>
     *
     * @return <code>ArrayList&lt;CodeBean&gt;</code> - un vettore ordinato di CodeBean, che rappresentano le tipologie di indicatori trovate
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public ArrayList<CodeBean> getIndicatorTypes()
                                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            AbstractList<CodeBean> types = new ArrayList<>();
            try {
                pst = con.prepareStatement(GET_INDICATOR_TYPES);
                pst.clearParameters();
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara il tipo
                    CodeBean type = new CodeBean();
                    // Valorizza il tipo
                    BeanUtil.populate(type, rs);
                    // Aggiunge il tipo alla lista
                    types.add(type);
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return (ArrayList<CodeBean>) types;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }


    /**
     * <p>Restituisce un ArrayList contenente tutte le strutture capofila
     * di misure, con all'interno le misure stesse.
     * Le capofila possono essere di vario sottotipo (capofila 1, capofila 2,
     * capofila 3) ma non di tipo gregarie.</p>
     * <p>Il metodo prende in input due date, dateAfter e dateBefore.
     * Per comprendere il significato di questi parametri, bisogna capire come questi
     * vengono "macinati" dalla query: p.es., se si seleziona l'anno 2025, la query
     * lo interpreta nel seguente modo:<pre>
     * SELECT MS.codice, data_scadenza FROM misura MS 
     * INNER JOIN misuramonitoraggio MM ON MS.codice = MM.codice
     * WHERE (MS.data_scadenza IS NULL OR MS.data_scadenza > '2025-01-01')
     * AND MM.data_ultima_modifica < '2025-12-31';</pre>
     * In questo modo, vengono selezionate solo le misure che NON risultano
     * scadute in date che precedono il primo giorno del 2025, e che quindi 
     * nel 2025 erano valide (p.es. si considera una misura con scadenza il 
     * 2 gennaio 2025 ma non si considera una misura scaduta il 30 dicembre 2024)
     * AND che NON risultano create dopo il 31 dicembre 2025 (p.es., se una
     * misura era stata dettagliata il 2 gennaio 2026 selezionando l'anno 2025
     * non esce, perch&eacute; nel 2025 non esisteva ancora).</p>
     *
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param dateAfter primo giorno dell'anno a partire dal quale la misura non si considera scaduta (p.es. '2026-01-01')  
     * @param dateBefore ultimo giorno dell'anno che rappresenta la soglia oltre la quale la misura non si considera esistente (p.es. '2026-12-31')
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ArrayList&lt;DepartmentBean&gt;</code> - un vettore ordinato di DepartmentBean, che rappresentano le capofila delle misure
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<DepartmentBean> getMeasuresByStructs(PersonBean user,
                                                          java.util.Date dateAfter,
                                                          java.util.Date dateBefore,
                                                          CodeBean survey)
                                                   throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2, rs3, rs4 = null;
            int nextParam = NOTHING;
            AbstractList<DepartmentBean> structs = new ArrayList<>();
            AbstractList<MeasureBean> measures = null;
            try {
                String capofilaLabel = CP1.substring(NOTHING, CP1.indexOf(BLANK_SPACE)) + PER_CENT;
                pst = con.prepareStatement(GET_STRUCTS_BY_ROLE);
                pst.clearParameters();
                pst.setString(++nextParam, capofilaLabel);
                pst.setInt(++nextParam, survey.getId());
                pst.setString(++nextParam, capofilaLabel);
                pst.setInt(++nextParam, survey.getId());
                pst.setString(++nextParam, capofilaLabel);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Inizializza elenco misure
                    measures = new ArrayList<>();
                    // Prepara la capofila
                    DepartmentBean capofila = new DepartmentBean();
                    // Prepara la capofila sotto forma di ItemBean (servirà al metodo di recupero indicatori)
                    ItemBean capofilaAsItem = new ItemBean();
                    // Valorizza la capofila
                    BeanUtil.populate(capofila, rs);
                    // Recupera il padre (solo livelli 4 e 3)
                    switch (capofila.getLivello()) {
                        case ELEMENT_LEV_4:
                            pst = null;
                            pst = con.prepareStatement(getQueryStructureParent(capofila.getId(), ELEMENT_LEV_4));
                            pst.clearParameters();
                            rs4 = pst.executeQuery();
                            if (rs4.next()) {
                                // Recupera il parent
                                DepartmentBean parent = new DepartmentBean();
                                BeanUtil.populate(parent, rs4);
                                capofila.setPadre(parent);
                                // Recupera il "grandparent"
                                pst.close();    // Non puo' essere null
                                pst = null;
                                rs4.close();    // Non puo' essere null
                                rs4 = null;
                                pst = con.prepareStatement(getQueryStructureParent(parent.getId(), ELEMENT_LEV_3));
                                pst.clearParameters();
                                rs4 = pst.executeQuery();
                                if (rs4.next()) {
                                    DepartmentBean grandparent = new DepartmentBean();
                                    BeanUtil.populate(grandparent, rs4);
                                    parent.setPadre(grandparent);
                                }
                            }
                            //capofilaAsItem.setCod1(NOTHING);
                            //capofilaAsItem.setCod2(NOTHING);
                            //capofilaAsItem.setCod3(NOTHING);
                            capofilaAsItem.setCod4(capofila.getId());
                            break;
                        case ELEMENT_LEV_3:
                            pst = null;
                            pst = con.prepareStatement(getQueryStructureParent(capofila.getId(), ELEMENT_LEV_3));
                            pst.clearParameters();
                            rs3 = pst.executeQuery();
                            if (rs3.next()) {
                                DepartmentBean parent = new DepartmentBean();
                                BeanUtil.populate(parent, rs3);
                                capofila.setPadre(parent);
                            }
                            capofilaAsItem.setCod3(capofila.getId());
                            break;
                        default:
                            capofilaAsItem.setCod2(capofila.getId());
                            //String msg = FOR_NAME + "Trovato un livello struttura (" + capofila.getLivello() +  ") di cui non interessa il padre." ;
                            //LOG.warning(msg);
                            break;
                    }
                    // Recupera le misure di ogni struttura
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(getMeasuresByStruct(survey.getId(), capofila.getId(), (byte) capofila.getLivello(), capofilaLabel, Utils.convert(dateAfter), Utils.convert(dateBefore)));
                    pst.clearParameters();
                    rs1 = pst.executeQuery();
                    while (rs1.next()) {
                        // Crea una misura vuota
                        MeasureBean measure = new MeasureBean();
                        // Lo valorizza col risultato della query
                        BeanUtil.populate(measure, rs1);
                        /* === Recupera le Fasi di attuazione della misura === */
                        nextParam = NOTHING;
                        pst = null;
                        ArrayList<ActivityBean> fasi = new ArrayList<>();
                        pst = con.prepareStatement(GET_MEASURE_ACTIVITIES);
                        pst.clearParameters();
                        pst.setString(++nextParam, measure.getCodice());
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setInt(++nextParam, survey.getId());
                        rs2 = pst.executeQuery();
                        while (rs2.next()) {
                            // Crea una fase vuota
                            ActivityBean fs = new ActivityBean();
                            // La valorizza col risultato della query
                            BeanUtil.populate(fs, rs2);
                            // Cerca l'indicatore collegato eventualmente alla fase
                            IndicatorBean ind = getIndicatorByActivity(user, fs, capofilaAsItem, dateAfter, dateBefore, survey);
                            // Aggiunge l'indicatore alla fase se significativo
                            if (ind != null) {
                                fs.setIndicatore(ind);
                            }
                            // Aggiunge la fase alla lista delle fasi di attuazione
                            fasi.add(fs);
                        }
                        measure.setFasi(fasi);
                        measure.setRilevazione(survey);
                        // La aggiunge alla lista delle misure 
                        measures.add(measure);
                    }
                    capofila.setMisure((ArrayList<MeasureBean>) measures);
                    structs.add(capofila);
                }
                // === ORDINAMENTO ALFABETICO GERARCHICO ===
                // Ordina considerando l'intera catena: Grandparent -> Parent -> Figlio
                structs.sort(java.util.Comparator.comparing(
                                                            DepartmentBean::getNomeGerarchicoCompleto, 
                                                            java.util.Comparator.nullsLast(java.lang.String.CASE_INSENSITIVE_ORDER)
                                                            )
                        );
                // Get out
                return (ArrayList<DepartmentBean>) structs;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio del bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce una fase di attuazione di dato id, appartenente 
     * a una misura di dato codice, nel contesto di una data rilevazione.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti 
     * @param code      il codice di una misura di cui si cercano le fasi
     * @param idF       identificativo della fase cercata
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ActivityBean</code> - la fase di attuazione cercata
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ActivityBean getMeasureActivity(PersonBean user,
                                           String code,
                                           int idF,
                                           int year,
                                           CodeBean survey)
                                    throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            int nextParam = NOTHING;
            ActivityBean fs = null;
            int previousYear = year - ELEMENT_LEV_1;
            Date from = Utils.convert(Utils.getFirstDayOfYear(previousYear));
            Date to = Utils.convert(Utils.getLastDayOfYear(previousYear));
            try {
                pst = con.prepareStatement(GET_MEASURE_ACTIVITIES);
                pst.clearParameters();
                pst.setString(++nextParam, code);
                pst.setInt(++nextParam, idF);
                pst.setInt(++nextParam, idF);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Crea una fase vuota
                    fs = new ActivityBean();
                    // La valorizza col risultato della query
                    BeanUtil.populate(fs, rs);
                    // Controlla se l'anno prima c'erano indicatori su questa fase
                    IndicatorBean oldInd = getIndicatorByActivity(user, fs, new ItemBean(), from, to, survey);
                    if (oldInd != null) {
                        oldInd.setTargetRivisto(String.valueOf(previousYear));
                        // Salva l'indicatore
                        fs.setIndicatoreOld(oldInd);
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return fs;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce elenco di indicatori di monitoraggio collegati 
     * ad una specifica fase di attuazione passata come parametro.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param fase      la fase di attuazione cui l'indicatore cercato puo' essere collegato
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>ArrayList&lt;IndicatorBean&gt;</code> - l'indicatore di monitoraggio collegato alla fase
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public ArrayList<IndicatorBean> getIndicatorsByActivity(PersonBean user,
                                                            ActivityBean fase,
                                                            CodeBean survey)
                                                     throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2 = null;
            ArrayList<IndicatorBean> indicators = new ArrayList<>();
            // TODO: Controllare se user è superuser
            try {
                int nextParam = NOTHING;
                pst = con.prepareStatement(GET_INDICATOR_BY_ACTIVITY_RAW);
                pst.clearParameters();
                pst.setInt(++nextParam, fase.getId());
                rs = pst.executeQuery();
                while (rs.next()) {
                    // Prepara il bean contenente i riferimenti
                    ItemBean data = new ItemBean();
                    // Valorizza il bean
                    BeanUtil.populate(data, rs);
                    // Recupera il tipo
                    CodeBean tipo = ConfigManager.getIndicatorTypesAsMap().get(new Integer(data.getCod3()));
                    // Recupera lo stato
                    CodeBean stato = new CodeBean(data.getCod4(), STATI_STRUTTURA[data.getCod4()], VOID_STRING, NOTHING);
                    // Recupera l'indicatore
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_INDICATOR);
                    pst.clearParameters();
                    pst.setInt(++nextParam, data.getCod1());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    if (rs1.next()) {
                        // Crea l'indicatore vuoto
                        IndicatorBean indicator = new IndicatorBean();
                        // Valorizza il bean
                        BeanUtil.populate(indicator, rs1);
                        // Vi aggiunge il tipo
                        indicator.setTipo(tipo);
                        // Vi aggiunge lo stato
                        indicator.setStato(stato);
                        // Vi aggiunge la fase
                        indicator.setFase(fase);
                        // Cerca le misurazioni
                        Vector<MeasurementBean> measurements = new Vector<>();
                        nextParam = NOTHING;
                        pst = null;
                        pst = con.prepareStatement(GET_MEASUREMENTS_BY_INDICATOR);
                        pst.clearParameters();
                        pst.setInt(++nextParam, indicator.getId());
                        pst.setInt(++nextParam, survey.getId());
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setNull(++nextParam, Types.INTEGER); // id_struttura_liv1
                        pst.setNull(++nextParam, Types.INTEGER); // id_struttura_liv2
                        pst.setNull(++nextParam, Types.INTEGER); // id_struttura_liv3
                        pst.setNull(++nextParam, Types.INTEGER); // id_struttura_liv4
                        rs2 = pst.executeQuery();
                        while (rs2.next()) {
                            MeasurementBean measurement = new MeasurementBean();
                            BeanUtil.populate(measurement, rs2);
                            Vector<FileDocBean> attachments = getFileDoc("misurazione", "all", measurement.getId(), measurement.getId());
                            measurement.setAllegati(attachments);
                            measurement.setIndicatore(indicator);
                            measurements.add(measurement);
                        }
                        indicator.setMisurazioni(measurements);
                        indicators.add(indicator);
                    }
                }
                // Get out
                return indicators;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }    
    
    
    /**
     * <p>Restituisce un indicatore di monitoraggio collegato ad una specifica
     * fase di attuazione passata come parametro ed avente la data target
     * non precedente a since e non successiva a to.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param fase      la fase di attuazione cui l'indicatore cercato puo' essere collegato
     * @param codes     oggetto incapsulante id della struttura monitorante
     * @param since     data di inizio validita' del target (l'indicatore sara' estratto se ha data target successiva a since)
     * @param to        data di fine validita' del target (l'indicatore sara' estratto se ha data target precedente a to)
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>IndicatorBea</code> - l'indicatore di monitoraggio collegato alla fase
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public IndicatorBean getIndicatorByActivity(PersonBean user,
                                                ActivityBean fase,
                                                ItemBean codes,
                                                java.util.Date since,
                                                java.util.Date to,
                                                CodeBean survey)
                                         throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2 = null;
            IndicatorBean indicator = null;
            // TODO: Controllare se user è superuser
            try {
                int nextParam = NOTHING;
                pst = con.prepareStatement(GET_INDICATOR_BY_ACTIVITY_RAW);
                pst.clearParameters();
                pst.setInt(++nextParam, fase.getId());
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Prepara il bean contenente i riferimenti
                    ItemBean data = new ItemBean();
                    // Valorizza il bean
                    BeanUtil.populate(data, rs);
                    // Recupera il tipo
                    CodeBean tipo = ConfigManager.getIndicatorTypesAsMap().get(Integer.valueOf(data.getCod3()));
                    // Recupera lo stato
                    CodeBean stato = new CodeBean(data.getCod4(), STATI_STRUTTURA[data.getCod4()], VOID_STRING, NOTHING);
                    // Recupera l'indicatore
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_INDICATOR_BY_ACTIVITY_AND_YEAR);
                    pst.clearParameters();
                    pst.setInt(++nextParam, fase.getId());
                    pst.setDate(++nextParam, Utils.convert(since));
                    pst.setDate(++nextParam, Utils.convert(to));
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    if (rs1.next()) {
                        // Crea l'indicatore vuoto
                        indicator = new IndicatorBean();
                        // Valorizza il bean
                        BeanUtil.populate(indicator, rs1);
                        // Vi aggiunge il tipo
                        indicator.setTipo(tipo);
                        // Vi aggiunge lo stato
                        indicator.setStato(stato);
                        // Vi aggiunge la fase
                        indicator.setFase(fase);
                        // Cerca le misurazioni
                        Vector<MeasurementBean> measurements = new Vector<>();
                        nextParam = NOTHING;
                        pst = null;
                        pst = con.prepareStatement(GET_MEASUREMENTS_BY_INDICATOR);
                        pst.clearParameters();
                        pst.setInt(++nextParam, indicator.getId());
                        pst.setInt(++nextParam, survey.getId());
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setInt(++nextParam, GET_ALL_BY_CLAUSE);
                        pst.setInt(++nextParam, codes.getCod1());
                        pst.setInt(++nextParam, codes.getCod2());
                        pst.setInt(++nextParam, codes.getCod3());
                        pst.setInt(++nextParam, codes.getCod4());
                        rs2 = pst.executeQuery();
                        while (rs2.next()) {
                            MeasurementBean measurement = new MeasurementBean();
                            BeanUtil.populate(measurement, rs2);
                            Vector<FileDocBean> attachments = getFileDoc("misurazione", "all", measurement.getId(), measurement.getId());
                            measurement.setAllegati(attachments);
                            measurement.setIndicatore(indicator);
                            measurements.add(measurement);
                        }
                        indicator.setMisurazioni(measurements);
                    }                    
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return indicator;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }

    
    /**
     * <p>Restituisce una misurazione di dato id.</p>
     * 
     * @param user      oggetto rappresentante la persona loggata, di cui si vogliono verificare i diritti
     * @param codes     oggetto incapsulante id della struttura monitorante
     * @param id        identificativo della misurazione cercata
     * @param since     data di inizio validita' del target (l'indicatore sara' estratto se ha data target successiva a since)
     * @param to        data di fine validita' del target (l'indicatore sara' estratto se ha data target precedente a to)
     * @param survey    oggetto contenente gli estremi della rilevazione
     * @return <code>MeasurementBean</code> - la misurazione cercata
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nel recupero di attributi obbligatori non valorizzati o in qualche altro tipo di puntamento
     */
    public MeasurementBean getMeasurement(PersonBean user,
                                          ItemBean codes,
                                          int id,
                                          java.util.Date since,
                                          java.util.Date to,
                                          CodeBean survey)
                                   throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs, rs1, rs2 = null;
            MeasurementBean measurement = null;
            IndicatorBean indicator = null;
            ActivityBean phase = null;
            // TODO: Controllare se user è superuser
            try {
                int nextParam = NOTHING;
                pst = con.prepareStatement(GET_MEASUREMENT);
                pst.clearParameters();
                pst.setInt(++nextParam, id);
                pst.setInt(++nextParam, survey.getId());
                rs = pst.executeQuery();
                if (rs.next()) {
                    // Prepara il bean
                    measurement = new MeasurementBean();
                    // Valorizza il bean
                    BeanUtil.populate(measurement, rs);
                    // Recupera l'indicatore che ha misurato
                    nextParam = NOTHING;
                    pst = null;
                    pst = con.prepareStatement(GET_INDICATOR);
                    pst.clearParameters();
                    pst.setInt(++nextParam, measurement.getOrdinale());
                    pst.setInt(++nextParam, survey.getId());
                    rs1 = pst.executeQuery();
                    if (rs1.next()) {
                        // Crea l'indicatore vuoto
                        indicator = new IndicatorBean();
                        // Valorizza il bean
                        BeanUtil.populate(indicator, rs1);
                        // Recupera la fase cui l'indicatore è collegato
                        nextParam = NOTHING;
                        pst = null;
                        pst = con.prepareStatement(GET_MEASURE_ACTIVITY);
                        pst.clearParameters();
                        pst.setInt(++nextParam, indicator.getOrdinale());
                        pst.setInt(++nextParam, survey.getId());
                        rs2 = pst.executeQuery();
                        if (rs2.next()) {
                            phase = new ActivityBean();
                            BeanUtil.populate(phase, rs2);
                            //indicator.setFase(phase);
                        }
                        // Arricchisce l'indicatore con gli altri dati
                        indicator = getIndicatorByActivity(user, phase, codes, since, to, survey);
                        // Arricchisce la misurazione con l'indicatore
                        measurement.setIndicatore(indicator);
                    }
                    // Aggiunge gli allegati
                    //Vector<FileDocBean> attachments = getFileDoc("misurazione", "all", measurement.getId(), measurement.getId());
                    Vector<?> misurazioni = measurement.getIndicatore().getMisurazioni();
                    for (MeasurementBean mes : (Vector<MeasurementBean>) misurazioni) {
                        if (mes.getId() == measurement.getId()) {
                            measurement.setAllegati(mes.getAllegati());
                            break;
                        }
                    }
                }
                // Just tries to engage the Garbage Collector
                pst = null;
                // Get out
                return measurement;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Bean non valorizzato; problema nella query.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Si e\' verificato un problema nell\'accesso ad un attributo obbligatorio di bean.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    

    /* ********************************************************** *
     *                    Metodi di INSERIMENTO                   *
     * ********************************************************** */
    
    /**
     * <p>Metodo per fare l'inserimento di un nuovo questionario.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @param items     numero di quesiti a cui rispondere e quindi numero di risposte da inserire
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public void insertAnswers(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params,
                              int items) 
                       throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        // Dizionario dei parametri contenente il codice della rilevazione
        LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
        // Dizionario dei parametri delle strutture scelte dall'utente
        LinkedHashMap<String, String> struct = params.get(PART_SELECT_STR);
        // Dizionario dei parametri dei processi scelti dall'utente
        LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
        // Dizionario dei parametri delle risposte date dall'utente
        LinkedHashMap<String, String> quest = params.get(PART_SELECT_QST);
        try {
            // Effettua la connessione
            con = rol_manager.getConnection();
            // Begin: ==>
            con.setAutoCommit(false);
            // TODO: Controllare se user è superuser
            /* === Se siamo qui vuol dire che ok   === */ 
            // Definisce un indice corrispondente al progressivo del quesito
            int index = NOTHING;
            while (index < items) {              
                pst = con.prepareStatement(INSERT_ANSWER);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Valore === */
                    pst.setString(++nextParam, quest.get("risp" + index));
                    /* === Note === */
                    String descr = null;
                    if (!quest.get("note" + index).equals(VOID_STRING)) {
                        descr = new String(quest.get("note" + index));
                        pst.setString(++nextParam, descr);
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Ordinale === */
                    pst.setInt(++nextParam, 10);
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Riferimento a quesito === */
                    pst.setInt(++nextParam, Integer.parseInt(quest.get("quid" + index)));
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    /* === Collegamento a struttura_liv1 === */
                    if (!struct.get("liv1").equals(VOID_STRING)) {
                        String idAsString = struct.get("liv1").substring(struct.get("liv1").indexOf('.') + 1,struct.get("liv1").indexOf('-'));
                        int id_struttura_liv1 = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_struttura_liv1);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a struttura_liv2 === */
                    if (!struct.get("liv2").equals(VOID_STRING)) {
                        String idAsString = struct.get("liv2").substring(struct.get("liv2").indexOf('.') + 1,struct.get("liv2").indexOf('-'));
                        int id_struttura_liv2 = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_struttura_liv2);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a struttura_liv3 === */
                    if (!struct.get("liv3").equals(VOID_STRING)) {
                        String idAsString = struct.get("liv3").substring(struct.get("liv3").indexOf('.') + 1,struct.get("liv3").indexOf('-'));
                        int id_struttura_liv3 = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_struttura_liv3);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a struttura_liv4 === */
                    if (!struct.get("liv4").equals(VOID_STRING)) {
                        String idAsString = struct.get("liv4").substring(struct.get("liv4").indexOf('.') + 1,struct.get("liv4").indexOf('-'));
                        int id_struttura_liv4 = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_struttura_liv4);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a macroprocesso_at === */
                    if (!proc.get("liv1").equals(VOID_STRING)) {
                        String idAsString = proc.get("liv1").substring(NOTHING,proc.get("liv1").indexOf('.'));
                        int id_macroprocesso_at = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_macroprocesso_at);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a processo_at === */
                    if (!proc.get("liv2").equals(VOID_STRING)) {
                        String idAsString = proc.get("liv2").substring(NOTHING,proc.get("liv2").indexOf('.'));
                        int id_processo_at = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_processo_at);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Collegamento a sottoprocesso_at === */
                    if (!proc.get("liv3").equals(VOID_STRING)) {
                        String idAsString = proc.get("liv3").substring(NOTHING,proc.get("liv3").indexOf('.'));
                        int id_subprocesso_at = Integer.parseInt(idAsString);
                        pst.setInt(++nextParam, id_subprocesso_at);
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // I progressivi partono da zero, quindi si ha postincremento finale
                index++;
            }
            // End: <==
            con.commit();
            pst.close();
            pst = null;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }

    
    /**
     * <p>Metodo per fare l'inserimento di un nuovo rischio.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public void insertRisk(PersonBean user, 
                           HashMap<String, LinkedHashMap<String, String>> params) 
                    throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi del rischio da inserire
            LinkedHashMap<String, String> risk = params.get(PART_INSERT_RISK);
            try {
                // Calcola il codice da inserire
                String code = getMaxRiskCode("USR");
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                pst = con.prepareStatement(INSERT_RISK);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    // Ottiene l'id
                    int maxRiskId = getMax("rischio_corruttivo");
                    /* === Id === */
                    pst.setInt(++nextParam, ++maxRiskId);
                    /* === Codice === */
                    pst.setString(++nextParam, code);
                    /* === Nome === */
                    pst.setString(++nextParam, risk.get("risk"));
                    /* === Descrizione === */
                    String descr = null;
                    if (!risk.get("desc").equals(VOID_STRING)) {
                        descr = new String(risk.get("desc"));
                        pst.setString(++nextParam, descr);
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Ordinale === */
                    pst.setInt(++nextParam, 110);
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di una nuova associazione
     * tra un rischio ed un sotto/processo, entrambi esistenti.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertRiskProcess(PersonBean user, 
                                  HashMap<String, LinkedHashMap<String, String>> params) 
                           throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri dei processi scelti dall'utente per l'associazione al rischio
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> risk = params.get(PART_INSERT_RISK_PROCESS);
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // Se è presente id sottoprocesso deve associare quello, altrimenti deve associare un processo
                String query = (!proc.get("liv3").equals(VOID_STRING) ? INSERT_RISK_SUBPROCESS : INSERT_RISK_PROCESS);
                String procCode = (!proc.get("liv3").equals(VOID_STRING) ? proc.get("liv3") : proc.get("liv2"));
                String procId = procCode.substring(NOTHING, procCode.indexOf(DOT)); 
                pst = con.prepareStatement(query);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Id Sotto/Processo === */
                    pst.setInt(++nextParam, Integer.parseInt(procId));
                    /* === Id Rischio === */
                    pst.setInt(++nextParam, Integer.parseInt(risk.get("risk")));
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di una nuova tupla identificante
     * la relazione ternaria tra un rischio ed un fattore abilitante,
     * nel contesto di un dato processo e di una data rilevazione.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertFactorRiskProcess(PersonBean user, 
                                        HashMap<String, LinkedHashMap<String, String>> params) 
                                 throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> risk = params.get(PART_INSERT_F_R_P);
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // Al momento (rilevazione AT2022 = triennio 2022-25) i sottoprocessi non sono gestiti
                pst = con.prepareStatement(INSERT_FACTOR_RISK_PROCESS);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Id Fattore === */
                    pst.setInt(++nextParam, Integer.parseInt(risk.get("fact")));
                    /* === Id Rischio === */
                    pst.setInt(++nextParam, Integer.parseInt(risk.get("risk")));
                    /* === Id Processo === */
                    pst.setInt(++nextParam, Integer.parseInt(risk.get("proc")));
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento dei valori degli indicatori di rischio
     * calcolati per ogni singolo processo su cui sia stata effettuata almeno
     * un'intervista.<br>
     * Assume che siano state gi&agrave; inserite (almeno una delle) 
     * motivazioni del giudizio sintetico.</p>
     *
     * @param user      utente loggato
     * @param mats      struttura contenente tutti i macroprocessi - e processi figli - corredati ciascuno dei valori dei propri indicatori di rischio 
     * @param notes     struttura contenente le motivazioni al giudizio sintetico gia' inserite
     * @param survey    oggetto contenente i dati della rilevazione 
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertIndicatorProcess(PersonBean user, 
                                       final ArrayList<ProcessBean> mats,
                                       final LinkedHashMap<Integer, ItemBean> notes,
                                       CodeBean survey) 
                                throws WebStorageException {
        // Controllo sull'input
        if (notes.isEmpty() || notes.size() == NOTHING) {
            return;
        }
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                 // Prepara i parametri per l'inserimento
                try {
                    // Per ogni macroprocesso
                    for (ProcessBean mat : mats) {
                        // Recupera i suoi processi
                        ArrayList<ProcessBean> processi = (ArrayList<ProcessBean>) mat.getProcessi();
                        // Prepara un progressivo
                        int index = NOTHING;
                        // Per ogni processo
                        for (ProcessBean pat : processi) {
                            // Recupera i suoi indicatori
                            LinkedHashMap<String, InterviewBean> indicators = pat.getIndicatori();
                            // I like explicit un/boxing
                            Integer patIdAsInteger = Integer.valueOf(pat.getId());
                            if (indicators != null) {
                                // Per ogni indicatore
                                for (java.util.Map.Entry<String, InterviewBean> entry : indicators.entrySet()) {
                                    String key = entry.getKey();
                                    InterviewBean value = entry.getValue();
                                    // Prepara la query
                                    pst = con.prepareStatement(INSERT_INDICATOR_PROCESS);
                                    // Prepara i parametri
                                    pst.clearParameters();
                                    // Definisce un indice per il numero di parametro da passare alla query
                                    int nextParam = NOTHING;
                                    /* === Id processo at === */
                                    pst.setInt(++nextParam, pat.getId());
                                    /* === Codice indicatore === */
                                    pst.setString(++nextParam, key);
                                    /* === Identificativo della rilevazione === */
                                    pst.setInt(++nextParam, survey.getId());
                                    /* === Valore === */
                                    // Converte il livello di rischio in un valore numerico
                                    int resultAsInt = Arrays.asList(LIVELLI_RISCHIO).indexOf(value.getInformativa());
                                    pst.setInt(++nextParam, resultAsInt);
                                    /* === Descrizione === */
                                    if (value.getDescrizione() != null && !value.getDescrizione().equals(VOID_STRING)) {
                                        pst.setString(++nextParam, value.getDescrizione());
                                    } else {
                                        // Dato facoltativo non inserito
                                        pst.setNull(++nextParam, Types.NULL);
                                    }
                                    /* === Note === */
                                    // TODO GESTIRE 
                                    // Questo campo si usa per motivare il giudizio sintetico
                                    // Effettuiamo il controllo non solo sul nome dell'indicatore
                                    // ma anche sull'ID del processo perché potrebbe anche non esservi una nota precedente
                                    if (key.equals(PI) && notes.containsKey(patIdAsInteger)) {
                                        pst.setString(++nextParam, notes.get(patIdAsInteger).getInformativa());
                                    } else {
                                        // Dato facoltativo non inserito
                                        pst.setNull(++nextParam, Types.NULL);
                                    }
                                    /* === Ordinale === */
                                    pst.setInt(++nextParam, index);
                                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                                    pst.setInt(++nextParam, user.getUsrId());
                                    // CR (Carriage Return) o 0DH
                                    pst.executeUpdate();
                                }
                            }
                        }
                    }
                } catch (AttributoNonValorizzatoException anve) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nel recupero di un attributo.\n" + anve.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, anve);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                if (pst != null) {
                    pst.close();
                    pst = null;
                }
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di una nuova misura di prevenzione
     * o mitigazione del rischio corruttivo.</p>
     * <p>About reusing the same PrepraredStatement across multiple updates 
     * (into the same transaction), Perplexity.ai said:<br /> 
     * <cite>&quot;There is a discussion about reusing a single 
     * PreparedStatement for multiple queries. The key point highlighted 
     * is that while it is possible to reuse a PreparedStatement 
     * for multiple executions of the same query efficiently, 
     * using it for different queries may lead to unexpected behavior 
     * or errors.<br />
     * Therefore, it is recommended to create separate PreparedStatement objects 
     * for different queries to ensure proper execution and avoid 
     * unexpected behavior. 
     * This approach helps maintain clarity, prevent errors, and ensure 
     * the intended behavior of each query execution.&quot;</cite><br />
     * And so did I.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public void insertMeasure(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params) 
                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement ps, pst, pst1, ps1, ps2, ps3, pstm = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri della misura inserita dall'utente
            LinkedHashMap<String, String> measure = params.get(PART_INSERT_MEASURE);
            // Lista dei tipi di misura di prevenzione/calmierazione del rischio
            ArrayList<CodeBean> types = ConfigManager.getMeasureTypes();
            // Prepara data e ora (potrebbero cambiare da una query all'altra se calcolate in itinere)
            java.sql.Date lastModifiedDate = Utils.convert(Utils.convert(Utils.getCurrentDate()));
            // Inoltre, la memorizzazione è più efficiente del ricalcolo
            Time lastModifiedTime = Utils.getCurrentTime();
            // Definisce un indice per il numero di parametro da passare alla query
            int nextParam = NOTHING;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                try {
                    /* ***************************************
                    ** === 1. QUERY inserimento misura   === */ 
                    pst = con.prepareStatement(INSERT_MEASURE);
                    pst.clearParameters();
                    /* === Carattere === */
                    String c = measure.get("char");
                    /* === Codice === */
                    int suffix = getCount("misura") + ELEMENT_LEV_1;
                    String code = "MP" + DOT + c + DOT + suffix;
                    pst.setString(++nextParam, code);
                    /* === Nome === */
                    pst.setString(++nextParam, measure.get("nome"));
                    /* === Descrizione === */
                    String descr = null;
                    if (!measure.get("desc").equals(VOID_STRING)) {
                        descr = new String(measure.get("desc"));
                        pst.setString(++nextParam, descr);
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Misura onerosa === */
                    pst.setString(++nextParam, measure.get("econ"));
                    /* === Data di scadenza === */
                    String expirationDateAsString = null;
                    if (!measure.get("data").equals(VOID_STRING)) {
                        expirationDateAsString = new String(measure.get("data"));
                        Date expirationDate = Utils.format(expirationDateAsString, "dd/MM/yyyy", DATA_SQL_PATTERN);
                        pst.setDate(++nextParam, Utils.convert(expirationDate));
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Ordinale === */
                    pst.setInt(++nextParam, suffix*10);
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                    pst.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    pst.executeUpdate();
                    /* ***********************************************************
                    ** === 2. QUERY inserimento relazione misura_carattere   === */ 
                    pst1 = con.prepareStatement(INSERT_MEASURE_CHARACTER);
                    pst1.clearParameters();
                    // Resetta il contatore parametri
                    nextParam = NOTHING;
                    /* === Codice misura === */
                    pst1.setString(++nextParam, code);
                    /* === Codice carattere === */
                    pst1.setString(++nextParam, c);
                    /* === Identificativo rilevazione === */
                    pst1.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    /* === Campi automatici === */
                    pst1.setDate(++nextParam, lastModifiedDate); // deve essere uguale a sopra
                    pst1.setTime(++nextParam, lastModifiedTime); // deve essere uguale a sopra
                    pst1.setInt(++nextParam, user.getUsrId());
                    pst1.executeUpdate();
                    /* *****************************************************************
                    /* === 3. QUERY contestuale di inserimento in misura_tipologia === */
                    ps = con.prepareStatement(INSERT_MEASURE_TYPE);
                    //ps.clearParameters();
                    for (CodeBean type : types) {
                        StringBuffer keyType = new StringBuffer("tip" + DASH + type.getId()); 
                        if (!measure.get(String.valueOf(keyType)).equals(VOID_STRING)) {
                            nextParam = NOTHING;
                            /* === Codice misura === */
                            ps.setString(++nextParam, code);
                            /* === Identificativo tipologia === */
                            ps.setInt(++nextParam, Integer.parseInt(measure.get(String.valueOf(keyType))));
                            /* === Identificativo rilevazione === */
                            ps.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                            /* === Campi automatici === */
                            ps.setDate(++nextParam, lastModifiedDate); // deve essere uguale a sopra
                            ps.setTime(++nextParam, lastModifiedTime); // deve essere uguale a sopra
                            ps.setInt(++nextParam, user.getUsrId());
                            ps.addBatch();
                        }
                        keyType = null;
                    }
                    // Execute the batch updates
                    int[] updateCounts = ps.executeBatch();
                    LOG.info(updateCounts.length + " tipologie di misura in transazione attiva.\n");
                    /* ******************************************************************************
                    ** === 4. QUERY contestuale di inserimento in misura_struttura (capofila 1) === */
                    ps1 = con.prepareStatement(INSERT_MEASURE_STRUCT);
                    // === Collegamento a struttura_liv1 ===
                    String sc1L1 = measure.get("sc1-1");
                    // === Collegamento a struttura_liv2 === 
                    String sc1L2 = measure.get("sc1-2");
                    // Se la L2 è "tutte" deve fare molte query
                    if (sc1L2.equals("*")) {
                        // Se la C1L2 è "tutte" (*) vuol dire che la misura dev'essere propagata su tutte le C1L2
                        String idC1L1AsString = sc1L1.substring(sc1L1.indexOf(DOT) + 1, sc1L1.indexOf(DASH));
                        // La capofila1-struttura_liv1 è obbligatoria
                        int idC1L1 = Integer.parseInt(idC1L1AsString);
                        // Rilevazione
                        CodeBean surveyAsBean = new CodeBean();
                        surveyAsBean.setId(Integer.parseInt(survey.get(PARAM_SURVEY)));
                        // Capofila 1
                        DepartmentBean c1 = new DepartmentBean();
                        c1.setId(idC1L1);
                        // Ottiene tutte le figlie L2 di L1
                        Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c1, surveyAsBean);
                        for (int i = 0; i < vS2.size(); i++) {
                            nextParam = NOTHING;
                            DepartmentBean s2 = vS2.get(i);
                            int s2id = s2.getId();
                            ps1.setString(++nextParam, CP1);
                            ps1.setInt(++nextParam, idC1L1);        // id capofila 1 livello 1
                            ps1.setInt(++nextParam, s2id);          // id capofila 1 livello 2
                            ps1.setNull(++nextParam, Types.NULL);   // id capofila 1 livello 3
                            ps1.setNull(++nextParam, Types.NULL);   // id capofila 1 livello 4
                            ps1.setString(++nextParam, code);       // codice misura
                            /* === Collegamento a rilevazione === */
                            ps1.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                            /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                            ps1.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                            ps1.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                            ps1.setInt(++nextParam, user.getUsrId());
                            ps1.addBatch();
                        }
                        updateCounts = ps1.executeBatch();                        
                    } else {
                        // Altrimenti la C1L2 dev'essere su una struttura specifica
                        nextParam = NOTHING;
                        ps1.setString(++nextParam, CP1);
                        // La capofila1-struttura_liv1 è obbligatoria
                        String idC1L1AsString = sc1L1.substring(sc1L1.indexOf(DOT) + 1, sc1L1.indexOf('-'));
                        int idC1L1 = Integer.parseInt(idC1L1AsString);
                        ps1.setInt(++nextParam, idC1L1);
                        // Qui c'è una sola C1L2 (a questo punto anch'essa obbligatoria)
                        String idC1L2AsString = sc1L2.substring(sc1L2.indexOf(DOT) + 1, sc1L2.indexOf('-'));
                        int idC1L2 = Integer.parseInt(idC1L2AsString);
                        ps1.setInt(++nextParam, idC1L2);
                        // === Collegamento a struttura_liv3 === 
                        String sc1L3 = measure.get("sc1-3");
                        if (!sc1L3.equals(VOID_STRING)) {
                            String idAsString = sc1L3.substring(sc1L3.indexOf(DOT) + 1, sc1L3.indexOf('-'));
                            int id = Integer.parseInt(idAsString);
                            ps1.setInt(++nextParam, id);
                        } else {
                            ps1.setNull(++nextParam, Types.NULL);
                        }
                        // === Collegamento a struttura_liv4 === 
                        String sc1L4 = measure.get("sc1-4");
                        if (!sc1L4.equals(VOID_STRING)) {
                            String idAsString = sc1L4.substring(sc1L4.indexOf(DOT) + 1, sc1L4.indexOf('-'));
                            int id = Integer.parseInt(idAsString);
                            ps1.setInt(++nextParam, id);
                        } else {
                            ps1.setNull(++nextParam, Types.NULL);
                        }
                        ps1.setString(++nextParam, code);
                        /* === Collegamento a rilevazione === */
                        ps1.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                        /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                        ps1.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                        ps1.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                        ps1.setInt(++nextParam, user.getUsrId());
                        // INVIO
                        ps1.executeUpdate();
                    }
                    /* ******************************************************************************
                    ** === 5. QUERY contestuale di inserimento in misura_struttura (capofila 2) === */
                    nextParam = NOTHING;
                    // Recupera i valori dell'eventuale struttura capofila 2
                    String sc2L1 = measure.get("sc2-1");
                    String sc2L2 = measure.get("sc2-2");
                    String sc2L3 = measure.get("sc2-3");
                    String sc2L4 = measure.get("sc2-4");
                    // Se non è vero che tutti questi valori sono vuoti
                    if (!(sc2L1.equals(VOID_STRING) && sc2L2.equals(VOID_STRING) && sc2L3.equals(VOID_STRING) && sc2L4.equals(VOID_STRING))) {
                        // Prepara la query
                        ps2 = con.prepareStatement(INSERT_MEASURE_STRUCT);
                        // Controlla subito il valore di C2L2 perché se la C2L2 è "tutte" deve fare molte query
                        if (sc2L2.equals("*")) {
                            // Se la C2L2 è "tutte" (*) vuol dire che la misura dev'essere propagata su tutte le C2L2
                            String idC2L1AsString = sc2L1.substring(sc2L1.indexOf(DOT) + 1, sc2L1.indexOf('-'));
                            int idC2L1 = Integer.parseInt(idC2L1AsString);
                            // Rilevazione
                            CodeBean surveyAsBean = new CodeBean();
                            surveyAsBean.setId(Integer.parseInt(survey.get(PARAM_SURVEY)));
                            // Capofila 2
                            DepartmentBean c2 = new DepartmentBean();
                            c2.setId(idC2L1);
                            // Ottiene tutte le figlie L2 di L1
                            Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c2, surveyAsBean);
                            for (int i = 0; i < vS2.size(); i++) {
                                DepartmentBean s2 = vS2.get(i);
                                int s2id = s2.getId();
                                ps2.setString(++nextParam, CP2);
                                ps2.setInt(++nextParam, idC2L1);        // id capofila 2 livello 1
                                ps2.setInt(++nextParam, s2id);          // id capofila 2 livello 2
                                ps2.setNull(++nextParam, Types.NULL);   // id capofila 2 livello 3
                                ps2.setNull(++nextParam, Types.NULL);   // id capofila 2 livello 4
                                ps2.setString(++nextParam, code);       // codice misura
                                /* === Collegamento a rilevazione === */
                                ps2.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                ps2.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                ps2.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                ps2.setInt(++nextParam, user.getUsrId());
                                ps2.addBatch();
                                nextParam = NOTHING;
                            }
                            updateCounts = ps2.executeBatch();
                        } else {
                            // Altrimenti la C2L2 dev'essere su una struttura specifica
                            ps2.setString(++nextParam, CP2);
                            // === Collegamento a struttura_liv1 ===
                            if (!sc2L1.equals(VOID_STRING) && !sc2L1.equals(String.valueOf(NOTHING))) {
                                String idAsString = sc2L1.substring(sc2L1.indexOf(DOT) + 1, sc2L1.indexOf('-'));
                                int id = Integer.parseInt(idAsString);
                                ps2.setInt(++nextParam, id);
                            } else {
                                ps2.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv2 === 
                            if (!sc2L2.equals(VOID_STRING)) {
                                String idAsString = sc2L2.substring(sc2L2.indexOf(DOT) + 1, sc2L2.indexOf('-'));
                                int id = Integer.parseInt(idAsString);
                                ps2.setInt(++nextParam, id);
                            } else {
                                ps2.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv3 === 
                            if (!sc2L3.equals(VOID_STRING)) {
                                String idAsString = sc2L3.substring(sc2L3.indexOf(DOT) + 1, sc2L3.indexOf('-'));
                                int id = Integer.parseInt(idAsString);
                                ps2.setInt(++nextParam, id);
                            } else {
                                ps2.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv4 === 
                            if (!sc2L4.equals(VOID_STRING)) {
                                String idAsString = sc2L4.substring(sc2L4.indexOf(DOT) + 1, sc2L4.indexOf('-'));
                                int id = Integer.parseInt(idAsString);
                                ps2.setInt(++nextParam, id);
                            } else {
                                ps2.setNull(++nextParam, Types.NULL);
                            }
                            ps2.setString(++nextParam, code);
                            /* === Collegamento a rilevazione === */
                            ps2.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                            /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                            ps2.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                            ps2.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                            ps2.setInt(++nextParam, user.getUsrId());
                            // INVIO
                            ps2.executeUpdate();
                        }
                    }
                    /* ******************************************************************************
                    ** === 6. QUERY contestuale di inserimento in misura_struttura (capofila 3) === */
                    nextParam = NOTHING;
                    // Recupera i valori dell'eventuale struttura capofila 2
                    String sc3L1 = measure.get("sc3-1");
                    String sc3L2 = measure.get("sc3-2");
                    String sc3L3 = measure.get("sc3-3");
                    String sc3L4 = measure.get("sc3-4");
                    // Se non è vero che tutti questi valori sono vuoti
                    if (!(sc3L1.equals(VOID_STRING) && sc3L2.equals(VOID_STRING) && sc3L3.equals(VOID_STRING) && sc3L4.equals(VOID_STRING))) {
                        // Prepara la query
                        ps3 = con.prepareStatement(INSERT_MEASURE_STRUCT);
                        // Controlla subito il valore di C3L2 perché se la C3L2 è "tutte" deve fare molte query
                        if (sc3L2.equals("*")) {
                            // Se la C3L2 è "tutte" (*) vuol dire che la misura dev'essere propagata su tutte le C3L2
                            String idC3L1AsString = sc3L1.substring(sc3L1.indexOf(DOT) + 1, sc3L1.indexOf(DASH));
                            int idC3L1 = Integer.parseInt(idC3L1AsString);
                            // Rilevazione
                            CodeBean surveyAsBean = new CodeBean();
                            surveyAsBean.setId(Integer.parseInt(survey.get(PARAM_SURVEY)));
                            // Capofila 3
                            DepartmentBean c3 = new DepartmentBean();
                            c3.setId(idC3L1);
                            // Ottiene tutte le figlie L2 di L1
                            Vector<DepartmentBean> vS2 = this.getStructuresByStructure(user, c3, surveyAsBean);
                            for (int i = 0; i < vS2.size(); i++) {
                                DepartmentBean s2 = vS2.get(i);
                                int s2id = s2.getId();
                                ps3.setString(++nextParam, CP3);
                                ps3.setInt(++nextParam, idC3L1);        // id capofila 2 livello 1
                                ps3.setInt(++nextParam, s2id);          // id capofila 2 livello 2
                                ps3.setNull(++nextParam, Types.NULL);   // id capofila 2 livello 3
                                ps3.setNull(++nextParam, Types.NULL);   // id capofila 2 livello 4
                                ps3.setString(++nextParam, code);       // codice misura
                                /* === Collegamento a rilevazione === */
                                ps3.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                ps3.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                ps3.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                ps3.setInt(++nextParam, user.getUsrId());
                                ps3.addBatch();
                                nextParam = NOTHING;
                            }
                            updateCounts = ps3.executeBatch();
                        } else {
                            // Altrimenti la C3L2 dev'essere su una struttura specifica
                            ps3.setString(++nextParam, CP3);
                            // === Collegamento a struttura_liv1 ===
                                if (!sc3L1.equals(VOID_STRING) && !sc3L1.equals(String.valueOf(NOTHING))) {
                                String idAsString = sc3L1.substring(sc3L1.indexOf(DOT) + 1, sc3L1.indexOf(DASH));
                                int id = Integer.parseInt(idAsString);
                                ps3.setInt(++nextParam, id);
                            } else {
                                ps3.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv2 === 
                            if (!sc3L2.equals(VOID_STRING)) {
                                String idAsString = sc3L2.substring(sc3L2.indexOf(DOT) + 1, sc3L2.indexOf(DASH));
                                int id = Integer.parseInt(idAsString);
                                ps3.setInt(++nextParam, id);
                            } else {
                                ps3.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv3 === 
                            if (!sc3L3.equals(VOID_STRING)) {
                                String idAsString = sc3L3.substring(sc3L3.indexOf(DOT) + 1, sc3L3.indexOf(DASH));
                                int id = Integer.parseInt(idAsString);
                                ps3.setInt(++nextParam, id);
                            } else {
                                ps3.setNull(++nextParam, Types.NULL);
                            }
                            // === Collegamento a struttura_liv4 === 
                            if (!sc3L4.equals(VOID_STRING)) {
                                String idAsString = sc3L4.substring(sc3L4.indexOf(DOT) + 1, sc3L4.indexOf(DASH));
                                int id = Integer.parseInt(idAsString);
                                ps3.setInt(++nextParam, id);
                            } else {
                                ps3.setNull(++nextParam, Types.NULL);
                            }
                            ps3.setString(++nextParam, code);
                            /* === Collegamento a rilevazione === */
                            ps3.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                            /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                            ps3.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                            ps3.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                            ps3.setInt(++nextParam, user.getUsrId());
                            // INVIO
                            ps3.executeUpdate();
                        }
                    }
                    /* ****************************************************************************
                    ** === 7. QUERY contestuali di inserimento in misura_struttura (gregarie) === */
                    pstm = con.prepareStatement(INSERT_MEASURE_STRUCT);
                    Set<String> keys = measure.keySet();
                    // Convert the Set to a List for reordering
                    //List<String> keysList = new ArrayList<>(keys);
                    // Reverse the List
                    //Collections.reverse(keysList); 
                    for (String key : keys) {
                        if (key.startsWith("sg")) {
                            String value = measure.get(key);
                            if (!value.equals(VOID_STRING)) {
                                if (key.endsWith(DASH + ELEMENT_LEV_1)) {
                                    nextParam = NOTHING;
                                    // === Ruolo struttura (gregaria) ===
                                    pstm.setString(++nextParam, GR);
                                    // === Collegamento a struttura_liv1 ===
                                    String idAsString = value.substring(value.indexOf('(') + 1, value.indexOf(')'));
                                    int id = Integer.parseInt(idAsString);
                                    pstm.setInt(++nextParam, id);
                                    // === Collegamento a struttura_liv2 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv3 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv4 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Codice misura ===
                                    pstm.setString(++nextParam, code);
                                    /* === Collegamento a rilevazione === */
                                    pstm.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                    pstm.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                    pstm.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                    pstm.setInt(++nextParam, user.getUsrId());
                                    pstm.addBatch();
                                } else if (key.endsWith(DASH + ELEMENT_LEV_2)) {
                                    nextParam = NOTHING;
                                    // === Ruolo struttura (gregaria) ===
                                    pstm.setString(++nextParam, GR);
                                    // === Collegamento a struttura_liv1 ===
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv2 === 
                                    String idAsString = value.substring(value.indexOf('(') + 1, value.indexOf(')'));
                                    int id = Integer.parseInt(idAsString);
                                    pstm.setInt(++nextParam, id);
                                    // === Collegamento a struttura_liv3 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv4 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Codice misura ===
                                    pstm.setString(++nextParam, code);
                                    /* === Collegamento a rilevazione === */
                                    pstm.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                    pstm.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                    pstm.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                    pstm.setInt(++nextParam, user.getUsrId());
                                    pstm.addBatch();
                                } else if (key.endsWith(DASH + ELEMENT_LEV_3)) {
                                    nextParam = NOTHING;
                                    // === Ruolo struttura (gregaria) ===
                                    pstm.setString(++nextParam, GR);
                                    // === Collegamento a struttura_liv1 ===
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv2 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv3 === 
                                    String idAsString = value.substring(value.indexOf('(') + 1, value.indexOf(')'));
                                    int id = Integer.parseInt(idAsString);
                                    pstm.setInt(++nextParam, id);
                                    // === Collegamento a struttura_liv4 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Codice misura ===
                                    pstm.setString(++nextParam, code);
                                    /* === Collegamento a rilevazione === */
                                    pstm.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                    pstm.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                    pstm.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                    pstm.setInt(++nextParam, user.getUsrId());
                                    pstm.addBatch();
                                } else if (key.endsWith(DASH + ELEMENT_LEV_4)) {
                                    nextParam = NOTHING;
                                    // === Ruolo struttura (gregaria) ===
                                    pstm.setString(++nextParam, GR);
                                    // === Collegamento a struttura_liv1 ===
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv2 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv3 === 
                                    pstm.setNull(++nextParam, Types.NULL);
                                    // === Collegamento a struttura_liv4 === 
                                    String idAsString = value.substring(value.indexOf('(') + 1, value.indexOf(')'));
                                    int id = Integer.parseInt(idAsString);
                                    pstm.setInt(++nextParam, id);
                                    // === Codice misura ===
                                    pstm.setString(++nextParam, code);
                                    /* === Collegamento a rilevazione === */
                                    pstm.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                                    pstm.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                                    pstm.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                                    pstm.setInt(++nextParam, user.getUsrId());
                                    pstm.addBatch();
                                } 
                            }
                        }
                    }
                    // Execute the batch updates
                    updateCounts = pstm.executeBatch();
                    LOG.info(updateCounts.length + " strutture gregarie in transazione attiva.\n");
                } catch (SQLException sqle) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella query di inserimento misura.\n" + sqle.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, sqle);
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
                LOG.info("Transazione committata.\n");
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di una nuova tupla identificante
     * la relazione ternaria tra un rischio ed una misura di prevenzione del
     * rischio stesso nel contesto di un dato processo e di una data rilevazione.</p>
     *  
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertMeasureRiskProcess(PersonBean user, 
                                         HashMap<String, LinkedHashMap<String, String>> params) 
                                  throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> measure = params.get(PART_INSERT_M_R_P);
            // Indice di parametro
            int index = ELEMENT_LEV_1;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // Al momento (rilevazione AT2022 = triennio 2022-25) i sottoprocessi non sono gestiti
                pst = con.prepareStatement(INSERT_MEASURE_RISK_PROCESS);
                pst.clearParameters();                
                try {
                    // Prepara i parametri per l'inserimento
                    int idRisk = Integer.parseInt(measure.get("risk"));
                    int idProc = Integer.parseInt(measure.get("proc"));
                    int totMes = Integer.parseInt(measure.get("size"));
                    // Recupera le misure suggerite
                    while (index < totMes) {
                        // Numero di parametro da passare alla query
                        int nextParam = NOTHING;
                        String key = "adv-" + index;
                        String mesCode = measure.get(key);
                        // Per ogni misura suggerita trovata deve inserire 1 tupla
                        if (!mesCode.equals(VOID_STRING)) {
                            /* === Codice Misura === */
                            pst.setString(++nextParam, mesCode);
                            /* === Id Rischio === */
                            pst.setInt(++nextParam, idRisk);
                            /* === Id Processo === */
                            pst.setInt(++nextParam, idProc);
                            /* === Collegamento a rilevazione === */
                            pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                            /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                            pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                            pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                            pst.setInt(++nextParam, user.getUsrId());
                            // CR (Carriage Return) o 0DH
                            pst.addBatch();
                        }
                        index++;
                    }
                    // Recupera la eventuale misura aggiuntiva
                    String mesCodeAdd = measure.get("meas");
                    // Inserisce la misura aggiuntiva
                    if (!mesCodeAdd.equals(VOID_STRING)) {
                        int nextParam = NOTHING;
                        /* === Codice Misura === */
                        pst.setString(++nextParam, mesCodeAdd);
                        /* === Id Rischio === */
                        pst.setInt(++nextParam, idRisk);
                        /* === Id Processo === */
                        pst.setInt(++nextParam, idProc);
                        /* === Collegamento a rilevazione === */
                        pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                        /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                        pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        pst.setInt(++nextParam, user.getUsrId());
                        // CR (Carriage Return) o 0DH
                        pst.addBatch();
                    }
                    // Execute the batch updates
                    int[] updateCounts = pst.executeBatch();
                    LOG.info(updateCounts.length + " misure in transazione attiva.\n");
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento dei dettagli relativi al monitoraggio
     * di una misura di prevenzione/mitigazione del rischio corruttivo.</p>
     * <p>About reusing the same PrepraredStatement across multiple updates 
     * (into the same transaction), Perplexity.ai said:<br /> 
     * <cite>&quot;There is a discussion about reusing a single 
     * PreparedStatement for multiple queries. Just don't do that.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertMeasureDetails(PersonBean user, 
                                     HashMap<String, LinkedHashMap<String, String>> params) 
                              throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement ps, pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri della misura inserita dall'utente
            LinkedHashMap<String, String> measure = params.get(PART_INSERT_MONITOR_DATA);
            // Lista delle fasi collegate a una misura monitorata
            //ArrayList<CodeBean> types = ConfigManager.getMeasureTypes();
            // Prepara data e ora (potrebbero cambiare da una query all'altra se calcolate in itinere)
            java.sql.Date lastModifiedDate = Utils.convert(Utils.convert(Utils.getCurrentDate()));
            // Inoltre, la memorizzazione è più efficiente del ricalcolo
            Time lastModifiedTime = Utils.getCurrentTime();
            // Definisce un indice per il numero di parametro da passare alla query
            int nextParam = NOTHING;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                try {
                    /* ************************************************
                    ** === 1. QUERY inserimento dettagli misura   === */ 
                    pst = con.prepareStatement(INSERT_MEASURE_DETAILS);
                    pst.clearParameters();
                    /* === Codice === */
                    String code = measure.get("code");
                    pst.setString(++nextParam, code);
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    /* === Obiettivo PIAO === */
                    pst.setString(++nextParam, measure.get("piao"));
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                    pst.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    pst.executeUpdate();
                    /* **************************************************
                    /* === 2. QUERY contestuale di inserimento fasi === */
                    ps = con.prepareStatement(INSERT_MEASURE_ACTIVITY);
                    //ps.clearParameters();
                    Set<String> keys = measure.keySet();
                    // Convert the Set to a List for reordering
                    int ordinale = 10;
                    // Reverse the List
                    //Collections.reverse(keysList); 
                    for (String key : keys) {
                        if (key.startsWith("fase")) {
                            String value = measure.get(key);
                            if (!value.equals(VOID_STRING)) {
                                //if (key.endsWith(DASH + ELEMENT_LEV_1)) {
                                nextParam = NOTHING;
                                /* === Nome fase === */
                                ps.setString(++nextParam, value);
                                /* === Ordinale fase === */
                                ps.setInt(++nextParam, ordinale);
                                // Incrementa l'ordinale
                                ordinale += 10;
                                /* === Campi automatici === */
                                ps.setDate(++nextParam, lastModifiedDate); // deve essere uguale a sopra
                                ps.setTime(++nextParam, lastModifiedTime); // deve essere uguale a sopra
                                ps.setInt(++nextParam, user.getUsrId());                          
                                /* === Codice misura === */
                                ps.setString(++nextParam, code);
                                /* === Identificativo rilevazione === */
                                ps.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                                ps.addBatch();
                            }
                            //key = null;
                        }
                    }
                    // Execute the batch updates
                    int[] updateCounts = ps.executeBatch();
                    LOG.info(updateCounts.length + " fasi della misura in transazione attiva.\n");
                } catch (SQLException sqle) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella query di inserimento misura monitorata.\n" + sqle.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, sqle);
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                ps.close();
                pst = ps = null;
                LOG.info("Transazione committata.\n");
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di un nuovo indicatore collegato
     * ad una fase di attuazione di una misura monitorata,
     * nel contesto di una data misura e di una data rilevazione.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertIndicatorMeasure(PersonBean user, 
                                       HashMap<String, LinkedHashMap<String, String>> params) 
                                throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente l'identificativo del rischio da associare
            LinkedHashMap<String, String> indicator = params.get(PART_INSERT_INDICATOR);
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                pst = con.prepareStatement(INSERT_MEASURE_INDICATOR);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Nome === */
                    pst.setString(++nextParam, indicator.get("nome"));
                    /* === Descrizione === */
                    pst.setString(++nextParam, indicator.get("desc"));
                    /* === Baseline === */
                    pst.setString(++nextParam, indicator.get("base"));
                    /* === Data Baseline === */
                    java.util.Date dataBaseline = Utils.format(indicator.get("database"), "dd/MM/yyyy", DATA_SQL_PATTERN);
                    java.sql.Date  dateAsSqlDate = Utils.convert(dataBaseline);
                    pst.setDate(++nextParam, dateAsSqlDate);
                    /* === Target === */
                    pst.setString(++nextParam, indicator.get("targ"));
                    /* === Data Target === */
                    java.util.Date dataTarg = Utils.format(indicator.get("datatarg"), "dd/MM/yyyy", DATA_SQL_PATTERN);
                    dateAsSqlDate = Utils.convert(dataTarg);
                    pst.setDate(++nextParam, dateAsSqlDate);
                    /* === Indicatore Semplice/Master === */
                    String masterAsString = new String(indicator.get("master"));
                    // The application can legitimately return: "1" | "0" | ""
                    boolean master = false;
                    // "1".equals(masterAsString)
                    if (String.valueOf(ELEMENT_LEV_1).equals(masterAsString)) {
                        master = true;  //   -> true for "1"
                    }
                    pst.setBoolean(++nextParam, master);
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Id Fase === */
                    pst.setInt(++nextParam, Integer.parseInt(indicator.get("fase")));
                    /* === Id Tipo === */
                    pst.setInt(++nextParam, Integer.parseInt(indicator.get("tipo")));
                    /* === Id Stato === */
                    pst.setInt(++nextParam, ELEMENT_LEV_1);
                    /* === Id Rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (ArrayIndexOutOfBoundsException aiobe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, aiobe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di una nuova misurazione.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void insertMeasurement(PersonBean user, 
                                  HashMap<String, LinkedHashMap<String, String>> params) 
                           throws WebStorageException {
        // Il try-with-resources apre e CHIUDERÀ AUTOMATICAMENTE la connessione alla fine
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            PreparedStatement pst2 = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi della misurazione da inserire
            LinkedHashMap<String, String> mon = params.get(PART_INSERT_MEASUREMENT);
            // Dizionario dei parametri contenente gli estremi della struttura che effettua la misurazione
            LinkedHashMap<String, String> struct = params.get(PART_SELECT_STR);
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                // Passa Statement.RETURN_GENERATED_KEYS qui!
                pst = con.prepareStatement(INSERT_MEASUREMENT, Statement.RETURN_GENERATED_KEYS);
                // In questo modo l'INSERT restituisce l'ID generato dal Serial
                pst.clearParameters();
                /* =========================================================
                 *       INSERIMENTO NELLA PRIMA TABELLA (misurazione)
                 * ========================================================= */
                // Definisce un indice per il numero di parametro da passare alla query
                int nextParam = NOTHING;
                /* === Risultato === */
                pst.setString(++nextParam, mon.get("valore"));
                /* === Azioni intraprese per raggiungere il risultato === */
                pst.setString(++nextParam, mon.get("azioni"));
                /* === Motivazioni del mancato raggiungimento del risultato === */
                String excuses = null;
                if (!mon.get("motivi").equals(VOID_STRING)) {
                    excuses = new String(mon.get("motivi"));
                    pst.setString(++nextParam, excuses);
                } else {
                    // Dato facoltativo non inserito
                    pst.setNull(++nextParam, Types.NULL);
                }
                /* === Domanda 1 === */
                String question1 = null;
                if (!mon.get("domanda1").equals(VOID_STRING)) {
                    question1 = new String(mon.get("domanda1"));
                    pst.setString(++nextParam, question1);
                } else {
                    // Dato facoltativo non inserito
                    pst.setNull(++nextParam, Types.NULL);
                }
                /* === Domanda 2 === */
                String question2 = null;
                if (!mon.get("domanda2").equals(VOID_STRING)) {
                    question2 = new String(mon.get("domanda2"));
                    pst.setString(++nextParam, question2);
                } else {
                    // Dato facoltativo non inserito
                    pst.setNull(++nextParam, Types.NULL);
                }
                /* === Domanda 3 === */
                String question3 = null;
                if (!mon.get("domanda3").equals(VOID_STRING)) {
                    question3 = new String(mon.get("domanda3"));
                    pst.setString(++nextParam, question3);
                } else {
                    // Dato facoltativo non inserito
                    pst.setNull(++nextParam, Types.NULL);
                }
                /* === Ultima misurazione === */
                pst.setBoolean(++nextParam, false);
                /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst.setInt(++nextParam, user.getUsrId());
                /* === Riferimento all'indicatore === */
                pst.setInt(++nextParam, Integer.parseInt(mon.get("ind")));
                /* === Collegamento a rilevazione === */
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                // CR (Carriage Return) o 0DH (esecuzione) prima INSERT
                pst.executeUpdate();
                // Recupera le chiavi generate tramite JDBC
                int idSerial = DEFAULT_ID;
                try (ResultSet generatedKeys = pst.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        idSerial = generatedKeys.getInt(ELEMENT_LEV_1);
                    } else {
                        String msg = FOR_NAME + "Inserimento fallito, nessun ID generato.\n";
                        LOG.severe(msg); 
                        throw new WebStorageException(msg);
                    }
                }
                /* =========================================================
                 * INSERIMENTO NELLA SECONDA TABELLA (misurazione_struttura)
                 * ========================================================= */                   
                pst2 = con.prepareStatement(INSERT_MEASUREMENT_STRUCTURE);
                pst2.clearParameters();
                // Sempre in transazione procede con la seconda query usando l'idGenerato
                nextParam = NOTHING;
                // Passiamo l'idSerial recuperato sopra come Chiave Primaria/Esterna
                pst2.setInt(++nextParam, idSerial);
                /* === Gestione dei parametri nullabili dei 4 livelli di organigramma === */
                String liv1 = struct.get("liv1");
                String liv2 = struct.get("liv2");
                String liv3 = struct.get("liv3");
                String liv4 = struct.get("liv4");
                if (liv1 != null && !liv1.equals(String.valueOf(NOTHING))) {
                    pst2.setInt(++nextParam, Integer.parseInt(liv1));
                } else {
                    // Types.INTEGER indica esplicitamente al database il tipo di dato della colonna, mentre Types.NULL è un tipo generico
                    pst2.setNull(++nextParam, Types.INTEGER);
                    // Usare Types.NULL potrebbe portare a errori di tipo “Could not determine data type of parameter”
                }
                if (liv2 != null && !liv2.equals(String.valueOf(NOTHING))) {
                    pst2.setInt(++nextParam, Integer.parseInt(liv2));
                } else {
                    pst2.setNull(++nextParam, Types.INTEGER);
                }
                if (liv3 != null && !liv3.equals(String.valueOf(NOTHING))) {
                    pst2.setInt(++nextParam, Integer.parseInt(liv3));
                } else {
                    pst2.setNull(++nextParam, Types.INTEGER);
                }
                if (liv4 != null && !liv4.equals(String.valueOf(NOTHING))) {
                    pst2.setInt(++nextParam, Integer.parseInt(liv4));
                } else {
                    pst2.setNull(++nextParam, Types.INTEGER);
                }
                /* === Collegamento a rilevazione === */
                pst2.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                pst2.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst2.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst2.setInt(++nextParam, user.getUsrId());                    
                // Esecuzione seconda INSERT
                pst2.executeUpdate();
                // Se tutto è andato a buon fine, facciamo il COMMIT definitivo
                con.commit();
                // End: <==
            } catch (SQLException sqle) {
                try { 
                    con.rollback(); 
                } catch (SQLException rbe) {
                    // Evita lo swallowing loggando l'errore
                    String msg = FOR_NAME + "Errore critico: impossibile effettuare il rollback della transazione.\n";
                    LOG.severe(msg + rbe.getMessage());
                }
                String msg = FOR_NAME + "Problema nel codice SQL o nella transazione.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException | NullPointerException e) {
                // Cattura cumulativa delle eccezioni applicative
                try { 
                    con.rollback(); 
                } catch (SQLException rbe) {
                    // Evita lo swallowing loggando l'errore
                    String msg = FOR_NAME + "Errore critico: impossibile effettuare il rollback della transazione.\n";
                    LOG.severe(msg + rbe.getMessage());
                }
                String msg = FOR_NAME + "Errore di logica o conversione dati.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
            } finally {
                // Chiudiamo esplicitamente gli statement per non lasciare cursori aperti su Postgres
                if (pst != null) {
                    try { 
                        pst.close(); 
                    } catch (SQLException sqle) {
                        String msg = FOR_NAME + "Impossibile effettuare la chiusura dello statement.\n";
                        LOG.severe(msg + sqle.getMessage());
                    }
                }
                if (pst2 != null) {
                    try { 
                        pst2.close(); 
                    } catch (SQLException sqle) {
                        String msg = FOR_NAME + "Impossibile effettuare la chiusura dello statement.\n";
                        LOG.severe(msg + sqle.getMessage());
                    }
                }
                // Ripristina l'autoCommit prima di rimettere la connessione nel pool
                try { 
                    con.setAutoCommit(true); 
                } catch (SQLException sqle) {
                    String msg = FOR_NAME + "Impossibile ripristinare l'autoCommit della connessione.\n";
                    LOG.severe(msg + sqle.getMessage());
                }
            // End Transazione: <==
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione/gestione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di un nuovo macroprocesso
     * censito a fini anticorruttivi.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>ProcessBean</code> - oggetto macroprocesso appena inserito
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public ProcessBean insertMacroAt(PersonBean user, 
                                     HashMap<String, LinkedHashMap<String, String>> params) 
                              throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Oggetto da restituire
            ProcessBean mat = null;
            try {
                // Recupera i valori necessari all'inserimento
                String idCodeArea = proat.get("liv0");
                String nomeMat = proat.get("liv1");
                // Calcola l'id da inserire
                int maxMatId = getMax("macroprocesso_at");
                // Calcola il codice macroprocesso da inserire
                String nextCode = getMatCode(idCodeArea);
                // Istanzia il macroprocesso da restituire
                mat = new ProcessBean();
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                pst = con.prepareStatement(INSERT_MACRO_AT);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Id === */
                    mat.setId(++maxMatId);
                    pst.setInt(++nextParam, mat.getId());
                    /* === Codice === */
                    mat.setCodice(nextCode);
                    pst.setString(++nextParam, mat.getCodice());
                    /* === Nome === */
                    mat.setNome(nomeMat);
                    pst.setString(++nextParam, mat.getNome());
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Collegamento ad area di rischio === */
                    pst.setInt(++nextParam, Integer.parseInt(idCodeArea.substring(NOTHING, idCodeArea.indexOf(DOT))));
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (ClassCastException cce) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + cce.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, cce);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
                return mat;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di un nuovo processo
     * censito a fini anticorruttivi.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>ProcessBean</code> - oggetto processo appena inserito
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public ProcessBean insertProcessAt(PersonBean user, 
                                       HashMap<String, LinkedHashMap<String, String>> params) 
                                throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Oggetto da restituire
            ProcessBean pat = null;
            try {
                // Recupera i valori necessari all'inserimento
                String idSurveyAsString = survey.get(PARAM_SURVEY);
                int idSurvey = Integer.parseInt(idSurveyAsString);
                String codeSurvey = survey.get("code");
                // Oggetto rilevazione ricostruito
                CodeBean sur = new CodeBean(idSurvey, codeSurvey, VOID_STRING, ELEMENT_LEV_1);
                // Estremi macroprocesso
                String idCodeArea = proat.get("liv0");
                String idCodeMacro = proat.get("liv1");
                int idMat = Integer.parseInt(idCodeMacro.substring(NOTHING, idCodeMacro.indexOf(DOT)));
                String codeMat = idCodeMacro.substring(idCodeMacro.indexOf(DOT) + 1, idCodeMacro.length());
                // Processo at
                String namePat = proat.get("liv2"); 
                // Calcola l'id da inserire
                int maxPatId = getMax("processo_at");
                // Calcola il codice processo da inserire
                String nextCode = getPatCode(user, idMat, codeMat, sur);
                // Istanzia il processo da restituire
                pat = new ProcessBean();
                // Ne istanzia anche il padre
                ProcessBean mat = new ProcessBean();
                mat.setId(idMat);
                mat.setCodice(codeMat);
                mat.setTag(idCodeMacro);
                mat.setAreaRischio(idCodeArea);
                // Imposta il padre
                pat.setPadre(mat);
                // Ridonda per comodità l'area di rischio (è la stessa del padre da regole di business)
                pat.setAreaRischio(idCodeArea);
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                pst = con.prepareStatement(INSERT_PROCESS_AT);
                pst.clearParameters();
                 // Prepara i parametri per l'inserimento
                try {
                    // Definisce un indice per il numero di parametro da passare alla query
                    int nextParam = NOTHING;
                    /* === Id === */
                    pat.setId(++maxPatId);
                    pst.setInt(++nextParam, pat.getId());
                    /* === Codice === */
                    pat.setCodice(nextCode);
                    pst.setString(++nextParam, pat.getCodice());
                    /* === Nome === */
                    pat.setNome(namePat);
                    pst.setString(++nextParam, pat.getNome());
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Collegamento a macroprocesso === */
                    pst.setInt(++nextParam, idMat);
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // CR (Carriage Return) o 0DH
                    pst.executeUpdate();
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
                return pat;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * Metodo per fare l'inserimento di nuovi input di processo.
     * Ci sono molti gradi di libert&agrave; da gestire perch&eacute; 
     * potrebbero esservi solo nuovi input, solo input esistenti 
     * oppure sia nuovi input sia input esistenti (solo la situazione
     * n&eacute; nuovi input n&eacute; input esistenti va evitata).
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>int</code> - l'id dell'ultimo input prima dell'inserimento
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public int insertInputs(PersonBean user, 
                            HashMap<String, LinkedHashMap<String, String>> params) 
                     throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement ps, pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente gli estremi degli input
            LinkedHashMap<String, String> input = params.get(PART_INSERT_INPUT);
            // Definisce un indice per il numero di parametro da passare alla query
            int nextParam = NOTHING;
            // Recupera i valori necessari all'inserimento            
            try {
                // Estremi della rilevazione
                String idSurveyAsString = survey.get(PARAM_SURVEY);
                int idSurvey = Integer.parseInt(idSurveyAsString);
                //String codeSurvey = survey.get("code");
                // Oggetto rilevazione ricostruito
                //CodeBean sur = new CodeBean(idSurvey, codeSurvey, VOID_STRING, ELEMENT_LEV_1);
                // Estremi processo
                String idPatAsString = proat.get("liv2");
                int idPat = Integer.parseInt(idPatAsString);
                // Calcola l'id da cui partire per gli inserimenti di nuovi input
                int maxInpId = getMax("input");
                int newIdInput = maxInpId;
                // Begin: ==>
                con.setAutoCommit(false);
                /* === 1. QUERY di inserimento input === */
                ps = con.prepareStatement(INSERT_INPUT);
                //ps.clearParameters();
                /* === 2. QUERY contestuale di inserimento relazione === */
                pst = con.prepareStatement(INSERT_INPUT_PROCESS);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */
                String prefixInp = "ine";
                String fieldName = "inn";
                String fieldDesc = "ind";
                String fieldFlag = "inf";
                // Flag per verificare che almeno un inserimento sia avvenuto
                boolean existSome = false;
                // Conta quanti input esistenti da collegare ci sono
                int inputToLink = Integer.parseInt(input.get(prefixInp));
                // L'array di input è almeno di 4; se ci sono più di 4 elementi o il primo campo "nuovo input" non è vuoto
                if (!input.get("inn-1").equals(VOID_STRING)) {
                    // Calcola il numero di nuovi input da inserire [n - (tot input da collegare)] / 3
                    int n = (input.size() - (inputToLink + ELEMENT_LEV_1)) /  ELEMENT_LEV_3;
                    // Puntatore di input corrente (input 1, input 2...)
                    int pointerInp = ELEMENT_LEV_1;
                    // Contatore di cicli
                    int cycles = NOTHING;
                    // Prepara i parametri per l'inserimento
                    do {
                        nextParam = NOTHING;
                        newIdInput += 1;
                        boolean interno = (input.get(fieldFlag + DASH + pointerInp).equals("0") ? false : true);
                        // === Id === 
                        ps.setInt(++nextParam, newIdInput);
                        // === Nome === 
                        ps.setString(++nextParam, input.get(fieldName + DASH + pointerInp));
                        // === Descrizione === 
                        String descr = null;
                        if (!input.get(fieldDesc + DASH + pointerInp).equals(VOID_STRING)) {
                            descr = new String(input.get(fieldDesc + DASH + pointerInp));
                            ps.setString(++nextParam, descr);
                        } else {
                            // Dato facoltativo non inserito
                            ps.setNull(++nextParam, Types.NULL);
                        }
                        // === Interno (true) o Esterno (false) === 
                        ps.setBoolean(++nextParam, interno);
                        // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === 
                        ps.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        ps.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        ps.setInt(++nextParam, user.getUsrId());
                        // === Collegamento a rilevazione === 
                        ps.setInt(++nextParam, idSurvey);
                        // Aggiunge allo stack
                        ps.addBatch();
                        /* === Collegamento a processo_at === */
                        nextParam = NOTHING;
                        // === Id Input === 
                        pst.setInt(++nextParam, newIdInput);
                        // === Id Processo === 
                        pst.setInt(++nextParam, idPat);
                        // === Id Rilevazione === 
                        pst.setInt(++nextParam, idSurvey);
                        // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === 
                        pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        pst.setInt(++nextParam, user.getUsrId());
                        // Aggiunge allo stack
                        pst.addBatch();
                        // Incrementa il puntatore di input corrente
                        pointerInp++;
                        // Incrementa il contatore di cicli
                        cycles++;
                    } while (cycles < n);
                    // Execute the batch updates
                    int[] inputs = ps.executeBatch();
                    int[] relations = pst.executeBatch();
                    // CR (Carriage Return) o 0DH
                    LOG.info(inputs.length + " input inseriti e " + relations.length + " relazioni tra processi e input in transazione attiva.\n");
                    existSome = true;
                } 
                // Verifica se vi sono input esistenti da collegare
                if (inputToLink > NOTHING) {
                    // Puntatore di input corrente (input 1, input 2...)
                    int pointerInp = ELEMENT_LEV_1;
                    // Contatore di cicli
                    int cycles = NOTHING;
                    // Processa gli input da collegare
                    do {
                        // Resetta il contatore dei parametri
                        nextParam = NOTHING;
                        pst.clearParameters();
                        // Recupera nome e (id)
                        String value = input.get(prefixInp + DASH + pointerInp);
                        // Recupera il nome dell'input
                        String name = value.substring(NOTHING, value.lastIndexOf('('));
                        // Recupera l'id dell'input
                        String idAsString = value.substring(value.lastIndexOf('(') + 1, value.lastIndexOf(')'));
                        int id = Integer.parseInt(idAsString);
                        /* === Id Input === */
                        pst.setInt(++nextParam, id);
                        /* === Id Processo === */
                        pst.setInt(++nextParam, idPat);
                        /* === Id Rilevazione === */
                        pst.setInt(++nextParam, idSurvey);
                        /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                        pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        pst.setInt(++nextParam, user.getUsrId());
                        // CR (Carriage Return) o 0DH
                        pst.addBatch();
                        // Incrementa il puntatore di input corrente
                        pointerInp++;
                        // Incrementa il contatore di cicli
                        cycles++;
                    } while (cycles < inputToLink);
                    // Execute the batch updates
                    int[] relations = pst.executeBatch();
                    // CR (Carriage Return) o 0DH
                    LOG.info(relations.length + " relazioni tra processi e input in transazione attiva.\n");
                    existSome = true;
                }
                // End: <==
                con.commit();
                pst.close();
                ps.close();
                pst = ps = null;
                // Se non ci sono né nuovi input da inserire né input esistenti da collegare, perché siamo qui?
                if (!existSome) {
                    ; // Se piace, gestire qui la situazione di invio form vuota
                }
                return maxInpId;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
            } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * Metodo per fare l'inserimento di nuove attivit&agrave; di processo.
     * Ci potrebbe essere l'accodamento di attivit&agrave; ad attivit&agrave;
     * gi&agrave; esistenti oppure l'inserimento di nuove attivit&agrave;
     * rispetto ad un processo non ancora articolato.
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>int</code> - l'id del processo appena inserito
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public int insertActivities(PersonBean user, 
                                HashMap<String, LinkedHashMap<String, String>> params) 
                         throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente gli estremi delle attività
            LinkedHashMap<String, String> activities = params.get(PART_INSERT_ACTIVITY);
            // Dizionario dei parametri contenente le descrizioni delle attività
            LinkedHashMap<String, String> descriptions = params.get("desc");
            // Dizionario delle attività ha certamente una entry
            if (activities.size() == ELEMENT_LEV_1) {
                ; // Se ce n'è una sola, gestire qui la situazione di invio form vuota
            }
            // Recupera i valori necessari all'inserimento            
            try {
                // Estremi della rilevazione
                String idSurveyAsString = survey.get(PARAM_SURVEY);
                int idSurvey = Integer.parseInt(idSurveyAsString);
                //String codeSurvey = survey.get("code");
                // Oggetto rilevazione ricostruito
                //CodeBean sur = new CodeBean(idSurvey, codeSurvey, VOID_STRING, ELEMENT_LEV_1);
                // Estremi processo
                String idPatAsString = proat.get("liv2");
                int idPat = Integer.parseInt(idPatAsString);
                // Calcola l'ordinale da cui partire per gli inserimenti di nuove attività
                String currentOrd = activities.get("ordb");
                // Calcola l'id attività
                int maxActId = getMax("attivita");
                int newIdAct = maxActId;
                // Begin: ==>
                con.setAutoCommit(false);
                // === QUERY di inserimento input === //
                pst = con.prepareStatement(INSERT_ACTIVITY);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */
                // Cicla sulle attività da inserire
                for (java.util.Map.Entry<String, String> entry : activities.entrySet()) {
                    // Definisce l'indice del parametro da passare
                    int nextParam = NOTHING;
                    // Incrementa l'identificativo
                    newIdAct += ELEMENT_LEV_1;
                    // Prepara i parametri per l'inserimento
                    pst.clearParameters();
                    // Chiave e valore
                    String key = entry.getKey();
                    String value = entry.getValue();
                    // Separa il codice attività passato
                    String[] parts = key.split("\\.");
                    // Se la chiave non è un codice deve saltare l'inserimento
                    if (parts.length != ELEMENT_LEV_4) {
                        continue;
                    }
                    // Converte l'ordinale e lo amplifica per un addendo fisso
                    int ordinale = Integer.parseInt(currentOrd) + 10;
                    // === Id === //
                    pst.setInt(++nextParam, newIdAct);
                    // === Codice === //
                    pst.setString(++nextParam, key);
                    // === Nome === //
                    pst.setString(++nextParam, value);
                    // === Descrizione === //
                    pst.setString(++nextParam, descriptions.get(key));
                    // === Ordinale === //
                    pst.setInt(++nextParam, ordinale);
                    // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    // === Riferimento a processo === //
                    pst.setInt(++nextParam, idPat);
                    // === Collegamento a rilevazione === //
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));                    
                    // CR (Carriage Return) o 0DH (Invio)
                    pst.addBatch();
                }
                // Execute the batch updates
                int[] rows = pst.executeBatch();
                LOG.info(rows.length + " attivita\' in transazione attiva.\n");
                // END: <==
                con.commit();
                pst.close();
                pst = null;
                return rows.length;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
            } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * Metodo per fare l'inserimento di nuove attivit&agrave; di processo.
     * Ci potrebbe essere l'accodamento di attivit&agrave; ad attivit&agrave;
     * gi&agrave; esistenti oppure l'inserimento di nuove attivit&agrave;
     * rispetto ad un processo non ancora articolato.
     *
     * @param user          utente loggato
     * @param activities    lista attivita' di processo da inserire
     * @param params        mappa contenente i parametri di navigazione
     * @return <code>int</code> - l'id del processo appena inserito
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public int insertActivitiesStructures(PersonBean user,
                                          ArrayList<ItemBean> activities,
                                          HashMap<String, LinkedHashMap<String, String>> params) 
                                   throws WebStorageException {
        // Controllo sull'input
        if (activities.isEmpty() || activities.size() == NOTHING) {
            return NOTHING;
        }
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Recupera i valori necessari all'inserimento            
            try {
                // Estremi della rilevazione
                String idSurveyAsString = survey.get(PARAM_SURVEY);
                int idSurvey = Integer.parseInt(idSurveyAsString);
                //String codeSurvey = survey.get("code");
                // Oggetto rilevazione ricostruito
                //CodeBean sur = new CodeBean(idSurvey, codeSurvey, VOID_STRING, ELEMENT_LEV_1);
                // Estremi processo
                String idPatAsString = proat.get("liv2");
                int idPat = Integer.parseInt(idPatAsString);
                // Calcola l'id struttura_attivita
                int maxTableId = getMax("struttura_attivita");
                int newIdTuple = maxTableId;
                // Begin: ==>
                con.setAutoCommit(false);
                // === QUERY di inserimento input === //
                pst = con.prepareStatement(INSERT_ACTIVITY_STRUCTS);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */
                // Cicla sulle attività da inserire
                for (ItemBean values : activities) {
                    // Definisce l'indice del parametro da passare
                    int nextParam = NOTHING;
                    // Incrementa l'identificativo
                    newIdTuple += ELEMENT_LEV_1;
                    // Prepara i parametri per l'inserimento
                    pst.clearParameters();
                    // === Id === //
                    pst.setInt(++nextParam, newIdTuple);
                    // === Id Struttura Livello 1 === //
                    if (values.getCod1() > NOTHING) {
                        pst.setInt(++nextParam, values.getCod1());
                    } else {    // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    // === Id Struttura Livello 2 === //
                    if (values.getCod2() > NOTHING) {
                        pst.setInt(++nextParam, values.getCod2());
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    // === Id Struttura Livello 3 === //
                    if (values.getCod3() > NOTHING) {
                        pst.setInt(++nextParam, values.getCod3());
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    // === Id Struttura Livello 4 === //
                    if (values.getCod4() > NOTHING) {
                        pst.setInt(++nextParam, values.getCod4());
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    // === Id Soggetto Contingente / Terzo / Interessato === //
                    if ((int) values.getValue1() > NOTHING) {
                        pst.setInt(++nextParam, (int) values.getValue1());
                    } else {
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    // === Id Attività === //
                    pst.setInt(++nextParam, values.getId());
                    // === Collegamento a rilevazione === //
                    pst.setInt(++nextParam, idSurvey); 
                    // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());                   
                    // CR (Carriage Return) o 0DH (Invio)
                    pst.addBatch();
                }
                // Execute the batch updates
                int[] rows = pst.executeBatch();
                LOG.info(rows.length + " relazioni in transazione attiva.\n");
                // END: <==
                con.commit();
                pst.close();
                pst = null;
                return rows.length;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
            } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * Metodo per fare l'inserimento di nuovi output di processo.
     * Ci sono molti gradi di libert&agrave; da gestire perch&eacute; 
     * potrebbero esservi solo nuovi output, solo output esistenti 
     * oppure sia nuovi output sia output esistenti (solo la situazione
     * n&eacute; nuovi output n&eacute; output esistenti va evitata).
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @return <code>int</code> - l'id dell'ultimo output prima dell'inserimento
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public int insertOutputs(PersonBean user, 
                             HashMap<String, LinkedHashMap<String, String>> params) 
                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement ps, pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente gli estremi dell'area di rischio
            LinkedHashMap<String, String> proat = params.get(PART_PROCESS);
            // Dizionario dei parametri contenente gli estremi degli output
            LinkedHashMap<String, String> output = params.get(PART_INSERT_OUTPUT);
            // Definisce un indice per il numero di parametro da passare alla query
            int nextParam = NOTHING;
            // Recupera i valori necessari all'inserimento            
            try {
                // Estremi della rilevazione
                String idSurveyAsString = survey.get(PARAM_SURVEY);
                int idSurvey = Integer.parseInt(idSurveyAsString);
                //String codeSurvey = survey.get("code");
                // Oggetto rilevazione ricostruito
                //CodeBean sur = new CodeBean(idSurvey, codeSurvey, VOID_STRING, ELEMENT_LEV_1);
                // Estremi processo
                String idPatAsString = proat.get("liv2");
                int idPat = Integer.parseInt(idPatAsString);
                // Calcola l'id da cui partire per gli inserimenti di nuovi input
                int maxOutId = getMax("output");
                int newIdOutput = maxOutId;
                // Begin: ==>
                con.setAutoCommit(false);
                /* === 1. QUERY di inserimento output === */
                ps = con.prepareStatement(INSERT_OUTPUT);
                //ps.clearParameters();
                /* === 2. QUERY contestuale di inserimento relazione === */
                pst = con.prepareStatement(INSERT_OUTPUT_PROCESS);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */
                String prefixOut = "oue";
                String fieldName = "oun";
                String fieldDesc = "oud";
                // Flag per verificare che almeno un inserimento sia avvenuto
                boolean existSome = false;
                // Conta quanti input esistenti da collegare ci sono
                int outputToLink = Integer.parseInt(output.get(prefixOut));
                // L'array di input è almeno di 4; se ci sono più di 4 elementi o il primo campo "nuovo input" non è vuoto:
                if (!output.get("oun-1").equals(VOID_STRING)) {
                    // Calcola il numero di nuovi input da inserire [n - (tot input da collegare)] / 3
                    int n = (output.size() - (outputToLink + ELEMENT_LEV_1)) /  ELEMENT_LEV_3;
                    // Puntatore di input corrente (input 1, input 2...)
                    int pointerOut = ELEMENT_LEV_1;
                    // Contatore di cicli
                    int cycles = NOTHING;
                    // Prepara i parametri per l'inserimento
                    do {
                        nextParam = NOTHING;
                        newIdOutput += 1;
                        // === Id === 
                        ps.setInt(++nextParam, newIdOutput);
                        // === Nome === 
                        ps.setString(++nextParam, output.get(fieldName + DASH + pointerOut));
                        // === Descrizione === 
                        String descr = null;
                        if (!output.get(fieldDesc + DASH + pointerOut).equals(VOID_STRING)) {
                            descr = new String(output.get(fieldDesc + DASH + pointerOut));
                            ps.setString(++nextParam, descr);
                        } else {
                            // Dato facoltativo non inserito
                            ps.setNull(++nextParam, Types.NULL);
                        }
                        // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === 
                        ps.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        ps.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        ps.setInt(++nextParam, user.getUsrId());
                        // === Collegamento a rilevazione === 
                        ps.setInt(++nextParam, idSurvey);
                        // Aggiunge allo stack
                        ps.addBatch();
                        /* === Collegamento a processo_at === */
                        nextParam = NOTHING;
                        // === Id Input === 
                        pst.setInt(++nextParam, newIdOutput);
                        // === Id Processo === 
                        pst.setInt(++nextParam, idPat);
                        // === Id Rilevazione === 
                        pst.setInt(++nextParam, idSurvey);
                        // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === 
                        pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        pst.setInt(++nextParam, user.getUsrId());
                        // Aggiunge allo stack
                        pst.addBatch();
                        // Incrementa il puntatore di input corrente
                        pointerOut++;
                        // Incrementa il contatore di cicli
                        cycles++;
                    } while (cycles < n);
                    // Execute the batch updates
                    int[] outputs = ps.executeBatch();
                    int[] relations = pst.executeBatch();
                    // CR (Carriage Return) o 0DH
                    LOG.info(outputs.length + " output inseriti e " + relations.length + " relazioni tra processi e output in transazione attiva.\n");
                    existSome = true;
                } 
                // Verifica se vi sono input esistenti da collegare
                if (outputToLink > NOTHING) {
                    // Puntatore di input corrente (input 1, input 2...)
                    int pointerOut = ELEMENT_LEV_1;
                    // Contatore di cicli
                    int cycles = NOTHING;
                    // Processa gli input da collegare
                    do {
                        // Resetta il contatore dei parametri
                        nextParam = NOTHING;
                        pst.clearParameters();
                        // Recupera nome e (id)
                        String value = output.get(prefixOut + DASH + pointerOut);
                        // Recupera il nome dell'input
                        String name = value.substring(NOTHING, value.lastIndexOf('('));
                        // Recupera l'id dell'input
                        String idAsString = value.substring(value.lastIndexOf('(') + 1, value.lastIndexOf(')'));
                        int id = Integer.parseInt(idAsString);
                        /* === Id Input === */
                        pst.setInt(++nextParam, id);
                        /* === Id Processo === */
                        pst.setInt(++nextParam, idPat);
                        /* === Id Rilevazione === */
                        pst.setInt(++nextParam, idSurvey);
                        /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                        pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                        pst.setInt(++nextParam, user.getUsrId());
                        // CR (Carriage Return) o 0DH
                        pst.addBatch();
                        // Incrementa il puntatore di input corrente
                        pointerOut++;
                        // Incrementa il contatore di cicli
                        cycles++;
                    } while (cycles < outputToLink);
                    // Execute the batch updates
                    int[] relations = pst.executeBatch();
                    // CR (Carriage Return) o 0DH
                    LOG.info(relations.length + " relazioni tra processi e output in transazione attiva.\n");
                    existSome = true;
                }
                // End: <==
                con.commit();
                pst.close();
                ps.close();
                pst = ps = null;
                // Se non ci sono né nuovi input da inserire né input esistenti da collegare, perché siamo qui?
                if (!existSome) {
                    ; // Se piace, gestire qui la situazione di invio form vuota
                }
                return maxOutId;
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
            } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'inserimento di un soggetto contingente.</p>
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public void insertSubject(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params) 
                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri del soggetto contingente
            LinkedHashMap<String, String> subject = params.get(PART_INSERT_SUBJECT);
            // Prepara data e ora (potrebbero cambiare da una query all'altra se calcolate in itinere)
            java.sql.Date lastModifiedDate = Utils.convert(Utils.convert(Utils.getCurrentDate()));
            // Inoltre, la memorizzazione è più efficiente del ricalcolo
            Time lastModifiedTime = Utils.getCurrentTime();
            // Definisce un indice per il numero di parametro da passare alla query
            int nextParam = NOTHING;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                try {
                    pst = con.prepareStatement(INSERT_SUBJECT);
                    pst.clearParameters();
                    /* === ID === */
                    int newId = getMax("soggetto_contingente") + ELEMENT_LEV_1;
                    pst.setInt(++nextParam, newId);
                    /* === Nome === */
                    pst.setString(++nextParam, subject.get("nome"));
                    /* === Descrizione === */
                    String descr = null;
                    if (!subject.get("desc").equals(VOID_STRING)) {
                        descr = new String(subject.get("desc"));
                        pst.setString(++nextParam, descr);
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);
                    }
                    /* === Ordinale === */
                    pst.setInt(++nextParam, 100);
                    /* === Soggetto Master (!master = archiviato) === */
                    pst.setBoolean(++nextParam, true);
                    /* === Struttura (si inserisce solo la foglia) === */
                    String strL1 = subject.get("str-1");
                    String strL2 = subject.get("str-2");
                    String strL3 = subject.get("str-3");
                    String strL4 = subject.get("str-4");
                    // Parte dal livello 4
                    if (!strL4.equals(VOID_STRING)) {
                        String idAsString = strL4.substring(strL4.indexOf(DOT) + ELEMENT_LEV_1, strL4.indexOf(DASH));
                        int id = Integer.parseInt(idAsString);
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 1
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 2
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 3
                        pst.setInt(++nextParam,  id);           // struttura liv 4
                    // Se non c'è livello 4 cerca la struttura di livello 3    
                    } else if (!strL3.equals(VOID_STRING)) {
                        String idAsString = strL3.substring(strL3.indexOf(DOT) + ELEMENT_LEV_1, strL3.indexOf(DASH));
                        int id = Integer.parseInt(idAsString);
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 1
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 2
                        pst.setInt(++nextParam,  id);           // struttura liv 3
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 4
                    // Se non c'è livello 3 cerca la struttura di livello 2    
                    } else if (!strL2.equals(VOID_STRING)) {
                        String idAsString = strL2.substring(strL2.indexOf(DOT) + ELEMENT_LEV_1, strL2.indexOf(DASH));
                        int id = Integer.parseInt(idAsString);
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 1
                        pst.setInt(++nextParam,  id);           // struttura liv 2                            
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 3
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 4
                    // Se non c'è livello 2 non ha senso cercare il livello 1
                    } else {
                        // Dato facoltativo non inserito
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 1
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 2                            
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 3
                        pst.setNull(++nextParam, Types.NULL);   // struttura liv 4
                    }
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === */
                    pst.setDate(++nextParam, lastModifiedDate); // accetta java.sql.Date
                    pst.setTime(++nextParam, lastModifiedTime); // accetta java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Tipo === */
                    pst.setInt(++nextParam, 17);
                    /* === Stato === */
                    pst.setInt(++nextParam, ELEMENT_LEV_1);
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    // Execute the batch updates
                    int updateCounts = pst.executeUpdate();
                    LOG.info(updateCounts + " in transazione.\n");
                } catch (SQLException sqle) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella query di inserimento soggetto.\n" + sqle.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, sqle);
                } catch (NumberFormatException nfe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, nfe);
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, npe);
                } catch (Exception e) {
                    String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
                LOG.info("Transazione committata.\n");
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }    
    
    
    /**
     * <p>Inserisce le informazioni relative ad un file, i cui 
     * estremi vengono comunicati in un dictionary passato come argomento.</p>
     * <p>Questo inserimento, una volta andato a buon fine, rappresenter&agrave;
     * una rappresentazione logica, nel database, di un allegato fisico presente
     * nel file system (del server).</p>
     * <p>Notare che non esiste alcuna garanzia che la rappresentazione logica
     * dell'allegato corrisponda effettivamente all'allegato fisico, nel senso
     * che, una volta terminato il caricamento, un utente con accessi alla 
     * directory degli upload potrebbe eliminare l'allegato fisico, mentre
     * l'allegato logico, ovvero la tupla inserita dal presente metodo, potrebbe
     * restare. Ci&ograve; porterebbe, a valle, alla generazione di un link che
     * produce un errore di tipo 404.</p> 
     * <p><small>Per evitare questo inconveniente,
     * &egrave; possibile prevedere meccanismi di protezione delle directories
     * e/o anche meccanismi di trigger che si riverberano sul db &ndash;
     * la cui implementazione comunque non attiene alla natura applicativa
     * dei sorgenti del presente software.</small></p>
     * 
     * @param params HashMap contenente gli estremi del file, al fine di inserire la tupla
     * @return identificativo, calcolato, per la tupla che rappresentera' logicamente l'allegato fisico
     * @throws WebStorageException se si verifica un problema SQL, nel recupero di attributi di bean, o in qualche altro puntamento
     */
    @SuppressWarnings("null")
    public int setFileDoc(HashMap<String, Object> params)
                   throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        String table = params.get("nomeEntita") + "_" + params.get("nomeAttributo");
        assert(!table.equals("_"));
        int nextId = DEFAULT_ID;
        try {
            // Campi passati da fuori
            if (params.containsKey("id")) {
                nextId = (Integer) params.get("id");
            } else {
                nextId = getMax(table) + 1;
            }
            String file = (String) params.get("file");
            String ext = (String) params.get("ext");
            String fileName = (String) params.get("nome");
            int idBelongs = (Integer) params.get("belongs");
            String title = (String) params.get("titolo");
            long size = (Long) params.get("dimensione");
            String mime = (String) params.get("mime");
            PersonBean user = (PersonBean) params.get("usr");
            int usr = user.getUsrId();
            // Campi calcolati al momento
            //String usr = user.getCognome() + String.valueOf(Utils.BLANK_SPACE) + user.getNome();
            java.sql.Date today = Utils.convert(Utils.convert(Utils.getCurrentDate()));
            Time now = Utils.getCurrentTime();
            // BEGIN
            con = rol_manager.getConnection();
            con.setAutoCommit(false); 
            String query =
                    "INSERT INTO " + table +
                    "   (   id" +
                    "   ,   file" +
                    "   ,   original" +
                    "   ,   id_" + params.get("nomeEntita") +
                    "   ,   titolo" +
                    "   ,   dimensione" +
                    "   ,   mime" +
                    "   ,   estensione" +
                    "   ,   data_ultima_modifica" +
                    "   ,   ora_ultima_modifica" +
                    "   ,   id_usr_ultima_modifica)" +
                    "   VALUES (" + String.valueOf(nextId) +// id
                    "   ,      '" + file + "'"  +           // file
                    "   ,      '" + fileName + "'"  +       // original file name
                    "   ,       " + idBelongs   +           // id belongs  
                    "   ,      '" + title + "'" +           // titolo      
                    "   ,       " + size        +           // dimensione
                    "   ,      '" + mime + "'"  +           // MIME
                    "   ,      '" + ext  + "'"  +           // file extension
                    "   ,      '" + today + "'" +           // oggi in SQL date
                    "   ,      '" + now + "'"   +           // ora in SQL time
                    "   ,      '" + usr + "'"   +           // usr id
                    ")" ;       
            pst = con.prepareStatement(query);
            pst.executeUpdate();
            // END
            con.commit();
            return nextId;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nella query di inserimento allegato.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }
    
    /* ********************************************************** *
     *                  Metodi di AGGIORNAMENTO                   *
     * ********************************************************** */
    
    /**
     * <p>Metodo per fare l'aggiornamento dei valori di una risposta data.</p>
     * <p>Essendo un'intervista identificata dall'insieme delle risposte
     * date, le quali a loro volta sono raggruppate in base a una specifica
     * data ed una specifica ora, non &egrave; possibile inserire nella risposta
     * una nuova data contestuale dal timestamp dell'aggiornamento.<br />
     * Come sviluppo evolutivo, si consiglia di aggiungere una nuova coppia
     * di campi 'data e ora' per memorizzare la data ed ora di effettivo primo
     * inserimento, e riservare i campi "data_ultima_modifica"  ed
     * "ora ultima modifica" effettivamente allo scopo per cui sono
     * nominati, ovvero per contenere data e ora dell'aggiornamento,
     * non del primo inserimento; occorrer&agrave; poi un porting
     * sui dati per travasare le informazioni attualmente contenute
     * nei due campi "data_ultima_modifica"  ed  "ora ultima modifica" 
     * nei nuovi campi "data inserimento" ed "ora inserimento" e un 
     * refactoring sul codice dell'applicazione.</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public void updateAnswer(PersonBean user, 
                             HashMap<String, LinkedHashMap<String, String>> params) 
                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri della risposta da aggiornare
            LinkedHashMap<String, String> quest = params.get(PART_RESUME_QST);
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                // Recupera l'identificativo del quesito
                int idQ = new Integer(quest.get("quid")).intValue();
                // Recupera la data originale della risposta
                Date questDate = Utils.format(survey.get("d"));
                // Recupera l'ora originale della risposta
                String questTimeAsString = params.get(PARAM_SURVEY).get("t").replaceAll("_", ":");
                Time questTime = Utils.format(questTimeAsString, TIME_SQL_PATTERN);
                // Controllo sull'input
                if (idQ > NOTHING) {
                    // Prepara la query
                    pst = con.prepareStatement(UPDATE_ANSWER);
                    // Prepara i parametri per l'inserimento
                    pst.clearParameters();
                    // Definisce l'indice del parametro da passare
                    int nextParam = NOTHING;
                    /* === Valore === */
                    pst.setString(++nextParam, quest.get("risp"));
                    /* === Note === */
                    pst.setString(++nextParam, quest.get("note"));
                    /* === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    /* === Riferimento a quesito === */
                    pst.setInt(++nextParam, idQ);
                    /* === Collegamento a rilevazione === */
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                    /* === Data originale === */
                    pst.setDate(++nextParam, Utils.convert(questDate)); // non accetta una String né una data java.util.Date, ma java.sql.Date
                    /* === Ora originale === */
                    pst.setTime(++nextParam, questTime);   // non accetta una String, ma un oggetto java.sql.Time
                    // Esecuzione
                    pst.executeUpdate();
                }
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (ArrayIndexOutOfBoundsException aiobe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, aiobe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (CommandException ce) {
            String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di tipo.\n" + ce.getMessage();
            LOG.severe(msg);
            throw new WebStorageException(msg, ce);
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'aggiornamento di una nota al giudizio sintetico.</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void updateNote(PersonBean user, 
                           HashMap<String, LinkedHashMap<String, String>> params) 
                    throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri del processo a cui è relativo il PxI
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri della nota da aggiornare
            LinkedHashMap<String, String> risk = params.get(PART_PI_NOTE);
            try {
                // BEGIN: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // === Se siamo qui vuol dire che ok   === //
                // Recupera l'identificativo del processo
                int idP = new Integer(proc.get("liv2")).intValue();
                // Recupera la nota
                String note = risk.get("note");
                // Prepara la query
                pst = con.prepareStatement(UPDATE_NOTE_BY_PROCESS);
                // Prepara i parametri per l'inserimento
                pst.clearParameters();
                // Definisce l'indice del parametro da passare
                int nextParam = NOTHING;
                // === Note === //
                pst.setString(++nextParam, note);
                // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst.setInt(++nextParam, user.getUsrId());
                // === Riferimento a processo === //
                pst.setInt(++nextParam, idP);
                // === Collegamento a rilevazione === //
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                // Invio
                pst.executeUpdate();
                // END: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (ArrayIndexOutOfBoundsException aiobe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, aiobe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'aggiornamento delle note di un processo_at.
     * NOTA: viene fatta a monte una serie di assunzioni:<ol>
     * <li>si assume che il processo sia gi&agrave; stato inserito
     * (in altri termini, le note vengono sempre inserite a valle dell'inserimento
     * di un processo, non contestualmente ad esso);</li>
     * <li>le note sono memorizzate nel campo "attivita" dell'entit&agrave;
     * processo (campo cos&iacute; chiamato per motivi storici e da non confondere
     * con le attivit&agrave; del processo, che sono sottoscomposizioni del
     * processo stesso)</li>
     * </ul></p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void updateNotes(PersonBean user, 
                            HashMap<String, LinkedHashMap<String, String>> params) 
                     throws WebStorageException {
        // Dizionario dei parametri contenente il codice della rilevazione
        LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
        // Dizionario dei parametri del processo a cui è relativo il PxI
        LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
        // Dizionario dei parametri della nota da aggiornare
        LinkedHashMap<String, String> risk = params.get(PART_UPDATE_NOTES);
        // TRY-WITH-RESOURCES: Apre e chiude AUTOMATICAMENTE sia la connessione che lo statement
        try (Connection con = rol_manager.getConnection();
             PreparedStatement pst = con.prepareStatement(UPDATE_NOTES_BY_PROCESS) ) {
            // BEGIN: ==>
            con.setAutoCommit(false);
            // TODO: Controllare se user è superuser
            try {
                // === Se siamo qui vuol dire che ok   === //
                // Recupera l'identificativo del processo
                int idP = Integer.valueOf(proc.get("liv2")).intValue();
                // Recupera la nota
                String note = risk.get("note");
                // Prepara i parametri per l'inserimento
                pst.clearParameters();
                // Definisce l'indice del parametro da passare
                int nextParam = NOTHING;
                // === Note === //
                pst.setString(++nextParam, note);
                // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst.setInt(++nextParam, user.getUsrId());
                // === Riferimento a processo === //
                pst.setInt(++nextParam, idP);
                // === Collegamento a rilevazione === //
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                // Invio
                pst.executeUpdate();
                // END: <== Se tutto va bene, effettua il commit
                con.commit();
            } catch (Exception e) {
                String msg = null;
                // In caso di QUALSIASI errore all'interno della transazione, esegue il rollback
                try {
                    msg = FOR_NAME + "Si e\' verificata un\'eccezione nel metodo di aggiornamento delle note di un processo.\n Tento il rollback!\n";
                    con.rollback();
                } catch (SQLException ex) {
                    msg = FOR_NAME + "Impossibile eseguire il rollback della transazione: " + ex.getMessage();
                    LOG.warning(msg);
                }
                // Rilancia l'eccezione per farla catturare dai catch esterni dedicati al logging
                throw new WebStorageException(msg, e);
            }
        } catch (NumberFormatException nfe) {
            String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
            LOG.severe(msg);
            throw new WebStorageException(msg, nfe);
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'aggiornamento dei numeri d'ordine delle attivit&agrave;.</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void updateActivities(PersonBean user, 
                                 HashMap<String, LinkedHashMap<String, String>> params) 
                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri del processo
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri delle attività da aggiornare
            LinkedHashMap<String, String> activities = params.get(PART_INSERT_ACTIVITY);
            try {
                // BEGIN: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // === Se siamo qui vuol dire che ok   === //
                // Recupera l'identificativo del processo
                int idP = new Integer(proc.get("liv2")).intValue();;
                // Prepara la query
                pst = con.prepareStatement(UPDATE_ORDER_BY_ACTIVITY);
                // Cicla sulle attività da aggiornare
                for (java.util.Map.Entry<String, String> entry : activities.entrySet()) {
                    // Definisce l'indice del parametro da passare
                    int nextParam = NOTHING;
                    // Prepara i parametri per l'inserimento
                    pst.clearParameters();
                    // Chiave e valore
                    String key = entry.getKey();
                    String value = entry.getValue();
                    // Converte opportunamente la chiave in identificativo
                    int id = Integer.parseInt(key);
                    // Converte il valore e lo amplifica per un fattore fisso
                    int ordinale = Integer.parseInt(value)*10;
                    // === Ordinale === //
                    pst.setInt(++nextParam, ordinale);
                    // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                    pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                    pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                    pst.setInt(++nextParam, user.getUsrId());
                    // === Identificativo attività === //
                    pst.setInt(++nextParam, id);
                    // === Riferimento a processo === //
                    pst.setInt(++nextParam, idP);
                    // === Collegamento a rilevazione === //
                    pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));                    
                    // CR (Carriage Return) o 0DH (Invio)
                    pst.addBatch();
                }
                // Execute the batch updates
                int[] relations = pst.executeBatch();
                LOG.info(relations.length + " relazioni tra processi e input in transazione attiva.\n");
                // END: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (ArrayIndexOutOfBoundsException aiobe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, aiobe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }
    
    
    /**
     * <p>Metodo per fare l'aggiornamento della descrizione di un'attivit&agrave;
     * (o fase di processo).</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void updateActivity(PersonBean user, 
                               HashMap<String, LinkedHashMap<String, String>> params) 
                        throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri del processo a cui è relativo il PxI
            LinkedHashMap<String, String> proc = params.get(PART_PROCESS);
            // Dizionario dei parametri della nota da aggiornare
            LinkedHashMap<String, String> activity = params.get(PART_UPDATE_ACTIVITY);
            try {
                // BEGIN: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // === Se siamo qui vuol dire che ok   === //
                // Recupera l'identificativo del processo
                int idP = new Integer(proc.get("liv2")).intValue();
                // Recupera l'identificativo dell'attività
                int idA = new Integer(activity.get("id")).intValue();
                // Recupera la nota
                String note = activity.get("desc");
                // Prepara la query
                pst = con.prepareStatement(UPDATE_ACTIVITY_NOTE);
                // Prepara i parametri per l'inserimento
                pst.clearParameters();
                // Definisce l'indice del parametro da passare
                int nextParam = NOTHING;
                // === Note === //
                pst.setString(++nextParam, note);
                // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst.setInt(++nextParam, user.getUsrId());
                // === ID attività === //
                pst.setInt(++nextParam, idA);                
                // === Riferimento a processo === //
                pst.setInt(++nextParam, idP);
                // === Collegamento a rilevazione === //
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                // Invio
                pst.executeUpdate();
                // END: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di interi.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }    
    
    
    /**
     * <p>Metodo per fare l'aggiornamento di un misura di mitigazione.</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void updateMeasure(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params) 
                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri del processo a cui è relativo il PxI
            LinkedHashMap<String, String> meas = params.get(PART_UPDATE_MEASURE);
            try {
                // BEGIN: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                // === Se siamo qui vuol dire che ok   === //
                // Recupera l'identificativo della misura
                String code = meas.get("code");
                // Recupera la data da aggiornare
                java.util.Date expirationDate = Utils.format(meas.get("data"), "dd/MM/yyyy", DATA_SQL_PATTERN);
                java.sql.Date  expirationDateAsSqlDate = Utils.convert(expirationDate);
                // Prepara la query
                pst = con.prepareStatement(UPDATE_MEASURE);
                // Prepara i parametri per l'inserimento
                pst.clearParameters();
                // Definisce l'indice del parametro da passare
                int nextParam = NOTHING;
                // === Data di scadenza === //
                pst.setDate(++nextParam, Utils.convert(expirationDateAsSqlDate));
                // === Campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                pst.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate()))); // non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                pst.setTime(++nextParam, Utils.getCurrentTime());   // non accetta una Stringa, ma un oggetto java.sql.Time
                pst.setInt(++nextParam, user.getUsrId());
                // === Codice misura da aggiornare === //
                pst.setString(++nextParam, code);
                // === Riferimento a rilevazione === //
                pst.setInt(++nextParam, Integer.parseInt(survey.get(PARAM_SURVEY)));
                // Invio
                pst.executeUpdate();
                // END: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (ClassCastException cce) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella conversione di oggetti.\n" + cce.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, cce);
            } catch (CommandException ce) {
                String msg = FOR_NAME + "Si e\' verificato un problema nel processamento di informazioni.\n" + ce.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, ce);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento a null.\n" + npe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, npe);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }

    
    /**
     * <p>Metodo per effettuare la cancellazione logica della relazione
     * tra un'attivit&agrave; (fase di processo) e una struttura o un 
     * soggetto contingente.</p> 
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    public void updateActivityStrSub(PersonBean user, 
                                     HashMap<String, LinkedHashMap<String, String>> params) 
                              throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            if (con == null) {
                String msg = FOR_NAME + "Connessione al database non disponibile (null).\n";
                LOG.severe(msg);
                throw new WebStorageException(msg);
            }
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri della nota da aggiornare
            LinkedHashMap<String, String> strsub = params.get(PART_UPDATE_ACT_STRSUB);
            // BEGIN: ==>
            con.setAutoCommit(false);
            // TODO: Controllare se user è superuser
            try {                
                // === Se siamo qui vuol dire che ok   === //
                int lev = NOTHING, idL = NOTHING, idS = NOTHING;
                // Recupera l'identificativo dell'attività
                int idA = Integer.valueOf(strsub.get("idac")).intValue();
                // Recupera il livello
                String levAsString = strsub.get("levl");
                // Se non c'è il livello vuol dire che c'è il soggetto contingente
                if (levAsString.equals(VOID_STRING)) {
                    idS = Integer.parseInt(strsub.get("idsu"));
                } else { // Altrimenti c'è la struttura
                    lev = Integer.parseInt(levAsString);
                    idL = Integer.parseInt(strsub.get("idst"));
                }
                // Recupera valori dei campi automatici: id utente, ora ultima modifica, data ultima modifica === *
                java.sql.Date date = Utils.convert(Utils.convert(Utils.getCurrentDate()));
                java.sql.Time time = Utils.getCurrentTime();
                int idU = user.getUsrId();
                int idR = Integer.parseInt(survey.get(PARAM_SURVEY));
                // Prepara la query
                String query = queryUpdateActivityStrSub(lev, idL, idS, idA, idR, date, time, idU);
                // Try-with-resources annidato per il PreparedStatement
                try (PreparedStatement pst = con.prepareStatement(query)) {
                    pst.executeUpdate();
                }
                // END: <==
                con.commit();
            } catch (Exception e) {
                // Esegue il rollback prima che la connessione venga chiusa dal try-with-resources esterno
                try {
                    con.rollback();
                } catch (SQLException rollbackEx) {
                    String rollbackMsg = FOR_NAME + "Errore critico durante il rollback della transazione.\n" + rollbackEx.getMessage();
                    LOG.severe(rollbackMsg);
                    e.addSuppressed(rollbackEx);
                }
                // Gestione differenziata delle eccezioni per differenziare i messaggi di log
                if (e instanceof NumberFormatException) {
                    String msg = FOR_NAME + "Si e' verificato un problema nella conversione di interi.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else if (e instanceof SQLException) {
                    String msg = FOR_NAME + "Problema nel codice SQL o nell'esecuzione dello statement.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else if (e instanceof NullPointerException) {
                    String msg = FOR_NAME + "Si e' verificato un problema in un puntamento a null.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else {
                    String msg = FOR_NAME + "Si e' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
            } finally {
                // Ripristina lo stato di default dell'autocommit (utile per il ritorno della connessione nel connection pool)
                try {
                    con.setAutoCommit(true);
                } catch (SQLException sqle) {
                    LOG.warning(FOR_NAME + "Impossibile ripristinare autoCommit a true: " + sqle.getMessage());
                }
            }
        } catch (WebStorageException wse) {
            // Rilancia direttamente le WebStorageException già formattate
            throw wse;
        } catch (Exception e) {
            // Cattura eventuali eccezioni in fase di apertura/chiusura della Connection
            String msg = FOR_NAME + "Problema nella gestione della connessione al database.\n" + e.getMessage();
            LOG.severe(msg);
            throw new WebStorageException(msg, e);
        }
    }
    
    
    /**
     * <p>Metodo per effettuare la cancellazione logica di una misura 
     * di mitigazione.</p> 
     * NOTA: non puo' funzionare perché misuramonitoraggio è referenziata dalla tabella fase
     * java.util.logging.Logger@2e766822: Problema nel codice SQL o nell'esecuzione dello statement.
     * ERROR: update or delete on table "misuramonitoraggio" violates foreign key constraint "fase_cod_misura_id_rilevazione_fkey" on table "fase"
     * Detail: Key (codice, id_rilevazione)=(MP.S.30, 3) is still referenced from table "fase".
     *
     * @param user      utente loggato
     * @param params    mappa contenente i parametri di navigazione
     * @throws WebStorageException se si verifica un problema nel cast da String a Date, nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public void deleteMeasure(PersonBean user, 
                              HashMap<String, LinkedHashMap<String, String>> params) 
                       throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            if (con == null) {
                String msg = FOR_NAME + "Connessione al database non disponibile (null).\n";
                LOG.severe(msg);
                throw new WebStorageException(msg);
            }
            // Dizionario dei parametri contenente il codice della rilevazione
            LinkedHashMap<String, String> survey = params.get(PARAM_SURVEY);
            // Dizionario dei parametri contenente il codice della misura da eliminare
            LinkedHashMap<String, String> meas = params.get(PART_DELETE_MEASURE);
            // BEGIN: ==>
            con.setAutoCommit(false);
            // TODO: Controllare se user è superuser
            try {                
                // === Se siamo qui vuol dire che ok   === //
                // Definisce l'indice del parametro da passare
                int nextParam = NOTHING;
                // Recupera il codice della misura da eliminare
                String code = meas.get("code");
                // Recupera valori dei campi automatici: data ultima modifica
                java.sql.Date date = Utils.convert(Utils.convert(Utils.getCurrentDate()));
                // ora ultima modifica,
                java.sql.Time time = Utils.getCurrentTime();
                // id utente
                int idU = user.getUsrId();
                // id rilevazione corrente
                int idR = Integer.parseInt(survey.get(PARAM_SURVEY));
                // Try-with-resources annidato per il PreparedStatement
                try (PreparedStatement psInsert = con.prepareStatement(CLONE_MEASURE);
                     PreparedStatement psUpdate = con.prepareStatement(ARCHIVE_MEASURE_MONITORAGGIO);
                     PreparedStatement psDelete = con.prepareStatement(DELETE_ORIGINAL_MEASURE)) {
                    // 1. INSERT in misura con id_rilevazione = 2
                    psInsert.setDate(++nextParam, date);
                    psInsert.setTime(++nextParam, time);
                    psInsert.setInt(++nextParam, idU);
                    psInsert.setDate(++nextParam, date); // usa setNull(4, Types.DATE) se può essere null
                    psInsert.setString(++nextParam, code);
                    psInsert.setInt(++nextParam, idR);
                    int inserted = psInsert.executeUpdate();
                    if (inserted == 0) {
                        throw new SQLException("Misura non trovata per archiviazione: codice=" + code);
                    }
                    // 2. UPDATE su misuramonitoraggio (se esiste una riga is-a, viene spostata su id_rilevazione = 2)
                    nextParam = NOTHING;
                    psUpdate.setDate(++nextParam, date);
                    psUpdate.setTime(++nextParam, time);
                    psUpdate.setInt(++nextParam, idU);
                    psUpdate.setString(++nextParam, code);
                    psUpdate.setInt(++nextParam, idR);
                    psUpdate.executeUpdate();
                    // 3. DELETE della misura originale
                    nextParam = NOTHING;
                    psDelete.setString(++nextParam, code);
                    psDelete.setInt(++nextParam, idR);
                    psDelete.executeUpdate();
                    if (psDelete.executeUpdate() == 0) {
                        throw new SQLException("Impossibile eliminare la misura originale: codice = " + code + ", rilevazione = " + idR);
                    }
                }
                // END: <==
                con.commit();
            } catch (Exception e) {
                // Esegue il rollback prima che la connessione venga chiusa dal try-with-resources esterno
                try {
                    con.rollback();
                } catch (SQLException rollbackEx) {
                    String rollbackMsg = FOR_NAME + "Errore critico durante il rollback della transazione.\n" + rollbackEx.getMessage();
                    LOG.severe(rollbackMsg);
                    e.addSuppressed(rollbackEx);
                }
                // Gestione differenziata delle eccezioni per differenziare i messaggi di log
                if (e instanceof NumberFormatException) {
                    String msg = FOR_NAME + "Si e' verificato un problema nella conversione di interi.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else if (e instanceof SQLException) {
                    String msg = FOR_NAME + "Problema nel codice SQL o nell'esecuzione dello statement.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else if (e instanceof NullPointerException) {
                    String msg = FOR_NAME + "Si e' verificato un problema in un puntamento a null.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else {
                    String msg = FOR_NAME + "Si e' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
            } finally {
                // Ripristina lo stato di default dell'autocommit (utile per il ritorno della connessione nel connection pool)
                try {
                    con.setAutoCommit(true);
                } catch (SQLException sqle) {
                    LOG.warning(FOR_NAME + "Impossibile ripristinare autoCommit a true: " + sqle.getMessage());
                }
            }
        } catch (WebStorageException wse) {
            // Rilancia direttamente le WebStorageException già formattate
            throw wse;
        } catch (Exception e) {
            // Cattura eventuali eccezioni in fase di apertura/chiusura della Connection
            String msg = FOR_NAME + "Problema nella gestione della connessione al database.\n" + e.getMessage();
            LOG.severe(msg);
            throw new WebStorageException(msg, e);
        }
    }    
    
    
    /**
     * <p>Aggiorna le informazioni relative alla dimensione di un file, i cui 
     * estremi vengono comunicati in un dictionary passato come argomento.</p>
     * <p>Notare che, almeno nel contesto di <code>Java 7</code>, con cui 
     * la presente applicazione &egrave; <cite>compliant</cite>, nel momento 
     * in cui un file si trova ancora in memoria volatile, 
     * cio&egrave; &ndash; in pratica &ndash; non in memoria di massa del server, 
     * Java non &egrave; in grado di calcolarne la dimensione. 
     * Per questo motivo, all'atto del caricamento
     * di un file vengono eseguite le seguenti operazioni, in transazione:
     * <ol>
     * <li>lettura del file da client e sua memorizzazione in RAM;</li>
     * <li>scrittura del file su server e salvataggio nel db della tupla che
     * rappresenta il file da un punto di vista logico;</li>
     * <li>lettura del file da disco (ovvero da file system del server); solo
     * ora &egrave; possibile calcolare la dimensione del file;</li>
     * <li>aggiornamento (postUpdate) della tupla che rappresenta il file
     * nel db, con indicazione della dimensione e di eventuali altre informazioni
     * non desumibili all'atto dell'upload.</li>
     * </ol>
     * Questo tipo di aggiornamento contestuale, anche se
     * logicamente successivo, ad un'altra operazione di scrittura 
     * prende il nome di <cite>meccanismo di post-update</cite> 
     * o <cite>postUpdate hook</cite> 
     * (nel caso specifico, si tratta di un <cite>post-insert</cite>).</p>
     *
     * @param params HashMap contenente gli estremi del file, al fine di aggiornare la tupla esatta e nel modo corretto
     * @return <code>boolean</code> - true se l'operazione di aggiornamento e' andata a buon fine
     * @throws WebStorageException se si verifica un problema SQL o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method", "null" })
    public boolean postUpdateFileDoc(HashMap<String, Object> params)
                              throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        String table = params.get("nomeEntita") + "_" + params.get("nomeAttributo");
        assert(!table.equals("_"));
        try {
            if (!params.containsKey("file")) {
                String msg = FOR_NAME + "Problema nel recupero di attributi del file.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg);
            }
            String file = (String) params.get("file");
            long size = (Long) params.get("dimensione");
            PersonBean user = (PersonBean) params.get("usr");
            // Campi calcolati al momento
            String usr = user.getCognome() + String.valueOf(Utils.BLANK_SPACE) + user.getNome();
            java.sql.Date today = Utils.convert(Utils.convert(Utils.getCurrentDate()));
            Time now = Utils.getCurrentTimeExactly();
            // BEGIN
            con = rol_manager.getConnection();
            con.setAutoCommit(false); 
            String query =
                    "UPDATE " + table +
                    "   SET dimensione = " + size +
                    "   ,   data_ultima_modifica =    '" + today + "'" +
                    "   ,   ora_ultima_modifica =     '"   + now + "'" + 
                    "   WHERE file = '" + file + "'"
                    ;
            pst = con.prepareStatement(query);
            pst.executeUpdate();
            // END
            con.commit();
            return true;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nella query di PostUpdate allegato.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (AttributoNonValorizzatoException anve) {
            String msg = FOR_NAME + "Problema nel PostUpdate allegato.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + anve.getMessage(), anve);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }
    
    /* ********************************************************** *
     *                  Metodi di ELIMINAZIONE                    *
     * ********************************************************** */
    
    /**
     * <p>Metodo per eliminare tutti i valori calcolati sugli indicatori
     * di rischio per i processi attraverso le interviste.<br>
     * Assume che siano state gi&agrave; inserite (almeno una delle) 
     * motivazioni del giudizio sintetico e quindi non effettua la cancellazione
     * se non trova tali note, che devono quindi essere state precedentemente
     * selezionate e inserite in una struttura di memoria.</p>
     *
     * @param user      utente loggato
     * @param notes     struttura contenente le motivazioni al giudizio sintetico gia' selezionate in precedenza
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche puntamento
     */
    @SuppressWarnings({ "static-method" })
    public void deleteIndicatorProcessResults(PersonBean user,
                                              final LinkedHashMap<Integer, ItemBean> notes) 
                                       throws WebStorageException {
        // Controllo sull'input
        if (notes.isEmpty() || notes.size() == NOTHING) {
            return;
        }
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            try {
                // Begin: ==>
                con.setAutoCommit(false);
                // TODO: Controllare se user è superuser
                /* === Se siamo qui vuol dire che ok   === */ 
                // Prepara la query
                pst = con.prepareStatement(DELETE_INDICATOR_PROCESS_RESULTS);
                // La query è senza parametri
                pst.clearParameters();
                // Esecuzione
                pst.executeUpdate();
                // End: <==
                con.commit();
                pst.close();
                pst = null;
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nella cancellazione dei valori degli indicatori di rischio.\n" + nfe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, nfe);
            } catch (ArrayIndexOutOfBoundsException aiobe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di liste.\n" + aiobe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, aiobe);
            } catch (SQLException sqle) {
                String msg = FOR_NAME + "Problema nel codice SQL o nella chiusura dello statement.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg); 
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (RuntimeException re) {
                String msg = FOR_NAME + "Si e\' verificato un problema in un puntamento.\n" + re.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, re);
        } catch (Exception e) {
                String msg = FOR_NAME + "Si e\' verificato un problema.\n" + e.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, e);
        }
    }
    
    /* ********************************************************** *
     *                      Metodi "di servizio"                  *
     * ********************************************************** */

    /**
     * <p>Restituisce un Vector di Command.</p>
     *
     * @return <code>Vector&lt;ItemBean&gt;</code> - lista di ItemBean rappresentanti ciascuno una Command dell'applicazione
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public Vector<ItemBean> lookupCommand()
                                   throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        ItemBean cmd = null;
        Vector<ItemBean> commands = new Vector<>();
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(LOOKUP_COMMAND);
            pst.clearParameters();
            rs = pst.executeQuery();
            while (rs.next()) {
                cmd = new ItemBean();
                BeanUtil.populate(cmd, rs);
                commands.add(cmd);
            }
            return commands;
        } catch (SQLException sqle) {
            throw new WebStorageException(FOR_NAME + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = "Connessione al database in stato inconsistente!\nAttenzione: la connessione vale " + con + "\n";
                LOG.severe(msg);
                throw new WebStorageException(FOR_NAME + msg + npe.getMessage(), npe);
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage(), sqle);
            }
        }
    }


    /**
     * <p>Restituisce
     * <ul>
     * <li>il massimo valore del contatore identificativo di una
     * tabella il cui nome viene passato come argomento</li>
     * <li>oppure zero se nella tabella non sono presenti record.</li>
     * </ul></p>
     *
     * @param table nome della tabella di cui si vuol recuperare il max(id)
     * @return <code>int</code> - un intero che rappresenta il massimo valore trovato, oppure zero se non sono stati trovati valori
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method", "null" })
    public int getMax(String table)
               throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        try {
            int count = 0;
            String query = SELECT_MAX_ID + table;
            con = rol_manager.getConnection();
            pst = con.prepareStatement(query);
            pst.clearParameters();
            rs = pst.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);
            }
            return count;
        }  catch (SQLException sqle) {
            String msg = FOR_NAME + "Impossibile recuperare il max(id).\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Restituisce
     * <ul>
     * <li>il minimo valore del contatore identificativo di una
     * tabella il cui nome viene passato come argomento</li>
     * <li>oppure zero se nella tabella non sono presenti record.</li>
     * </ul></p>
     *
     * @param table nome della tabella di cui si vuol recuperare il min(id)
     * @return <code>int</code> - un intero che rappresenta il minimo valore trovato, oppure zero se non sono stati trovati valori
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method", "null" })
    public int getMin(String table)
               throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        try {
            int count = 0;
            String query = SELECT_MIN_ID + table;
            con = rol_manager.getConnection();
            pst = con.prepareStatement(query);
            pst.clearParameters();
            rs = pst.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);
            }
            return count;
        }  catch (SQLException sqle) {
            String msg = FOR_NAME + "Impossibile recuperare il max(id).\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }

    
    /**
     * <p>Restituisce
     * <ul>
     * <li>il massimo codice del rischio se per tale categoria di codice  
     * ne sono stati gi&agrave; inseriti</li>
     * <li>oppure il primo codice se nella tabella non sono presenti rischi 
     * inseriti nella categoria identificata da quel tipo di codice.</li>
     * </ul></p>
     *
     * @param code prefisso del codice di cui si vuol recuperare il primo codice nuovo utile all'inserimento
     * @return <code>String</code> - il codice utile all'inserimento
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public String getMaxRiskCode(String code)
                          throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            CodeBean prevCode = null;
            String nextCode = null;
            StringBuffer codeFormatted = new StringBuffer()
                    .append(code)
                    .append(PER_CENT);
            try {
                pst = con.prepareStatement(SELECT_MAX_RISK_CODE);
                pst.clearParameters();
                pst.setString(1, String.valueOf(codeFormatted));
                rs = pst.executeQuery();
                if (rs.next()) {
                    prevCode = new CodeBean();
                    BeanUtil.populate(prevCode, rs);
                    String prevCodeAsString = prevCode.getNome();
                    if (prevCodeAsString != null && !prevCodeAsString.equals(VOID_STRING)) {
                        // Identifica l'ultimo progressivo per la tipologia di codice data
                        int start = prevCodeAsString.indexOf(DOT);
                        int maxCode = Integer.parseInt(prevCodeAsString.substring(++start, prevCodeAsString.length()));
                        // Lo incrementa di un'unità
                        ++maxCode;
                        // Genera il nuovo codice
                        nextCode = code + DOT + Utils.parseString(maxCode);
                    } else {
                        nextCode = code + DOT + "01";
                    }
                } else {
                    nextCode = code + DOT + "01";
                }
                return nextCode;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Probabile problema nel recupero del codice del rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (ArrayIndexOutOfBoundsException aiobe) {
                String msg = FOR_NAME + "Si e\' verificato un problema nello scorrimento di stringhe.\n" + aiobe.getMessage();
                LOG.severe(msg);
                throw new WebStorageException(msg, aiobe);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Problema nella conversione da String a intero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            }  catch (SQLException sqle) {
                String msg = FOR_NAME + "Impossibile recuperare il max(code).\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        }
    }
    
    
    /**
     * <p>Restituisce il codice del macroprocesso da utilizzare, data la sua
     * area di rischio.
     * Il codice dell'area di rischio passata ha il seguente formato:
     * <pre>idArea.codiceArea</pre>.
     * <ul>
     * <li>Se nell'area di rischio considerata non ci sono ancora
     * macroprocessi, restituisce<br> 
     * "&lt;CODICE_AREA&gt;.01"</li>
     * <li>invece, se sono gi&agrave; presenti macroprocessi, individua
     * l'ultimo e restituisce<br> 
     * "&lt;CODICE_AREA&gt;.&lt;ULTIMO PROGRESSIVO + 1&gt;".</li>
     * </ul>
     * I progressivi sono concepiti in 2-digits, con uno zero che precede
     * il numero per i progressivi da 1 a 9 e senza zero per i progressivi
     * da 10 in poi.<br> 
     * Oltre il progressivo 99 si passa ovviamente a 3 cifre,
     * e così via.<br><hr>
     * Il metodo funziona sempre, anche per progressivi malformati; esempio:<pre>
     * Next code for PER.02: PER.03
     * Next code for RIC.99: RIC.100
     * Next code for ABC.10: ABC.11
     * Next code for XYZ.9:  XYZ.10
     * Next code for TEST.0: TEST.1
     * </pre></p>
     *
     * @param code id e codice, nel formato #.XYZ, dell'area di rischio relativamente alla quale si vuol generare il codice macroprocesso_at 
     * @return <code>String</code> - il codice macroprocesso, nel formato XYZ.##, utile all'inserimento
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method" })
    public String getMatCode(String code)
                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            // ID dell'area di rischio cui il macro_at va collegato
            String idAreaAsString = code.substring(NOTHING, code.indexOf(DOT));
            // Conversione
            int idArea = Integer.parseInt(idAreaAsString);
            // Codice dell'area di rischio cui il macro_at va collegato
            String codeArea = code.substring(code.indexOf(DOT) + 1);
            // Oggetto per memorizzare eventuale codice del macroprocesso esistente entro l'area data
            CodeBean matCode = null;
            // Codice da inserire del Macroprocesso_at appartenente all'area data
            String nextCode = null;
            // Fa la query per individuare eventuale max codice macro_at collegato all'area data 
            try {
                pst = con.prepareStatement(SELECT_MAX_MAT_CODE);
                pst.clearParameters();
                pst.setInt(1, idArea);
                rs = pst.executeQuery();
                if (rs.next()) {
                    matCode = new CodeBean();
                    BeanUtil.populate(matCode, rs);
                    String currentCode = matCode.getNome();
                    if (currentCode != null && !currentCode.equals(VOID_STRING)) {
                        // Separa il codice macro_at (p.es. RIC.04) trovato in prefisso e parte numerica
                        String[] parts = currentCode.split("\\.");
                        // Controllo sull'input
                        if (parts.length != ELEMENT_LEV_2) {
                            throw new IllegalArgumentException("Invalid code format. Expected format: PREFIX.NUMBER");
                        }
                        // Assegnazione dei due token estratti alle variabili
                        String prefix = parts[NOTHING]; // e.g., "PER" or "RIC"
                        String numberPart = parts[ELEMENT_LEV_1]; // e.g., "02" or "04"
                        int number = Integer.parseInt(numberPart);
                        // Incrementa la parte numerica                 
                        number++; 
                        // Determina quanti zeri c'erano nel codice originale
                        int leadingZeros = numberPart.length() - Integer.toString(number).length();
                        // Costruisce una nuova parte numerica aggiungendo uno zero iniziale sse <10
                        String newNumberPart = String.format("%0" + (leadingZeros + Integer.toString(number).length()) + "d", new Integer(number));
                        // Genera il nuovo codice
                        nextCode = prefix + DOT + newNumberPart;
                    } else {
                        nextCode = codeArea + DOT + "01";
                    }
                } else {
                    nextCode = codeArea + DOT + "01";
                }
                return nextCode;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Probabile problema nel recupero del codice del rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Problema nella conversione da String a intero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            }  catch (SQLException sqle) {
                String msg = FOR_NAME + "Impossibile recuperare il max(code).\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (Exception e) {
            String msg = FOR_NAME + "Si e\' verificato un puntamento errato.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + e.getMessage(), e);
        } 
    }
    
    
    /**
     * <p>Restituisce il codice del processo da utilizzare, dato il suo
     * macroprocesso.</p>
     * 
     * @param user      utente di cui si vogliono verificare i diritti
     * @param idMat     identificativo macroprocesso cui collegare il nuovo processo
     * @param survey    estremi della rilevazione
     * @return <code>String</code> - il codice processo, nel formato XYZ.##, utile all'inserimento
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    public String getPatCode(PersonBean user, 
                             int idMat, 
                             String codeMat,
                             CodeBean survey)
                      throws WebStorageException {
        try (Connection con = rol_manager.getConnection()) {
            PreparedStatement pst = null;
            ResultSet rs = null;
            // ID dell'area di rischio cui il macro_at va collegato
            //String idMatAsString = code.substring(code.indexOf(DOT), code.length());
            // Conversione
            //int idMat = Integer.parseInt(idMatAsString);
            // Codice dell'area di rischio cui il macro_at va collegato
            //String codeArea = code.substring(code.indexOf(DOT) + 1);
            // Oggetto per memorizzare eventuale codice del macroprocesso esistente entro l'area data
            CodeBean patCode = null;
            // Codice da inserire del Macroprocesso_at appartenente all'area data
            String nextCode = null;
            // Fa la query per individuare eventuale max codice macro_at collegato all'area data 
            try {
                pst = con.prepareStatement(SELECT_MAX_PAT_CODE);
                pst.clearParameters();
                pst.setInt(1, idMat);
                rs = pst.executeQuery();
                if (rs.next()) {
                    patCode = new CodeBean();
                    BeanUtil.populate(patCode, rs);
                    String currentCode = patCode.getNome();
                    // Se c'è già un processo sul dato macroprocesso, deve incrementarne il progressivo
                    if (currentCode != null && !currentCode.equals(VOID_STRING)) {
                        // Separa il codice macro_at (p.es. RIC.02.03) trovato in prefisso e parte numerica
                        String[] parts = currentCode.split("\\.");
                        // Controllo sull'input
                        if (parts.length != ELEMENT_LEV_3) {
                            throw new IllegalArgumentException("Invalid code format. Expected format: PREFIX.NUMBER.NUMBER");
                        }
                        // Assegnazione dei tre token estratti alle variabili
                        String prefix = parts[NOTHING]; // e.g., "PER" or "RIC"
                        String numberPart = parts[ELEMENT_LEV_1]; // e.g., "02" or "04"
                        String processPart = parts[ELEMENT_LEV_2]; // e.g., "02" or "04"
                        int number = Integer.parseInt(processPart);
                        // Incrementa la parte numerica                 
                        number++; 
                        // Determina quanti zeri c'erano nel codice originale
                        int leadingZeros = processPart.length() - Integer.toString(number).length();
                        // Costruisce una nuova parte numerica aggiungendo uno zero iniziale sse <10
                        String newNumberPart = String.format("%0" + (leadingZeros + Integer.toString(number).length()) + "d", new Integer(number));
                        // Genera il nuovo codice
                        nextCode = patCode.getInformativa() + DOT + newNumberPart;
                    // Se non c'è ancora un processo sul dato macroprocesso, gli assegna il progressivo '01'
                    } else {
                        ProcessBean mat = this.getMacroSubProcessAtByIdOrCode(user, idMat, codeMat, ELEMENT_LEV_1, survey);
                        nextCode = mat.getCodice() + DOT + "01";
                    }
                // Default
                } else {
                    ProcessBean mat = this.getMacroSubProcessAtByIdOrCode(user, idMat, codeMat, ELEMENT_LEV_1, survey);
                    nextCode = mat.getCodice() + DOT + "01";
                }
                return nextCode;
            } catch (AttributoNonValorizzatoException anve) {
                String msg = FOR_NAME + "Probabile problema nel recupero del codice del rischio.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + anve.getMessage(), anve);
            } catch (NumberFormatException nfe) {
                String msg = FOR_NAME + "Problema nella conversione da String a intero.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + nfe.getMessage(), nfe);
            }  catch (SQLException sqle) {
                String msg = FOR_NAME + "Impossibile recuperare il max(code).\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + sqle.getMessage(), sqle);
            } finally {
                try {
                    con.close();
                } catch (NullPointerException npe) {
                    String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                    LOG.severe(msg);
                    throw new WebStorageException(msg + npe.getMessage());
                } catch (SQLException sqle) {
                    throw new WebStorageException(FOR_NAME + sqle.getMessage());
                }
            }
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema con la creazione della connessione.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (Exception e) {
            String msg = FOR_NAME + "Si e\' verificato un puntamento errato.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + e.getMessage(), e);
        } 
    }
    
    
    /**
     * <p>Restituisce
     * <ul>
     * <li>il numero di record di una
     * tabella il cui nome viene passato come argomento</li>
     * <li>oppure zero se nella tabella non sono presenti record.</li>
     * </ul></p>
     *
     * @param table nome della tabella di cui si vuol recuperare il numero di tuple
     * @return <code>int</code> - un intero che rappresenta il numero di tuple trovato, oppure zero se non sono stati trovati record
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "static-method", "null" })
    public int getCount(String table)
               throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        try {
            int count = NOTHING;
            String query = SELECT_COUNT + table;
            con = rol_manager.getConnection();
            pst = con.prepareStatement(query);
            pst.clearParameters();
            rs = pst.executeQuery();
            if (rs.next()) {
                count = rs.getInt(1);
            }
            return count;
        }  catch (SQLException sqle) {
            String msg = FOR_NAME + "Impossibile recuperare il numero di tuple di " + table + ".\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }
    
    
    /**
     * <p>Restituisce un valore boolean <code>true</code> se esiste un file
     * di dato nome, in data entit&agrave; e dato attributo, 
     * tutti passati come argomenti.</p>
     *
     * @param nomeEntita prefisso del nome dell'entit&agrave; in cui verificare l'esistenza dell'allegato
     * @param nomeAttributo suffisso del nome dell'entit&agrave; in cui verificare l'esistenza dell'allegato
     * @param nomeFile nome del file di cui verificare la presenza nell'entit&agrave; di nome ricavabile dai parametri
     * @return <code>boolean</code> - true se il nome del file &egrave; gi&agrave; presente, false altrimenti
     * @throws WebStorageException se si verifica un problema di tipo SQL o in qualche puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public boolean existsFileName(String nomeEntita, 
                                  String nomeAttributo,
                                  String nomeFile)
                           throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        String table = nomeEntita + "_" + nomeAttributo;        
        String query =
                "SELECT " +  table + ".*" +
                "  FROM "  + table +
                "   WHERE file = ?";
        try {
            con = rol_manager.getConnection();
            try {
                pst = con.prepareStatement(query);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nel puntamento della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            }
            pst.clearParameters();
            pst.setString(1, nomeFile);
            rs = pst.executeQuery();
            // Il nome esiste già
            if (rs.next()) {
                return true;
            }
            // Il nome non esiste
            return false;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nella query.\n";
            LOG.severe(msg); 
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg); 
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }
    
    
    /**
     * <p>Restituisce un Vector di FileDocBean estratti da data entit&agrave;
     * e dato attributo, entrambi passati come argomenti.</p>
     * <p>In particolare, potrebbero esistere pi&uacute; tabelle di allegati
     * per ciascuna entit&agrave; referenziata (p.es. 'dipartimento_all',
     * 'dipartimento_logo' etc.), per cui il suffisso della tabella potrebbe
     * variare ed &egrave; stato parametrizzato.</p>
     *
     * @param nomeEntita nome dell'entit&agrave; da cui estrarre gli allegati
     * @param nomeAttributo suffisso del nome della tabella dei fileset referenzianti
     * @param idBelongs identificativo dell'entita' cui gli allegati fanno riferimento
     * @param getAll intero usato come clausola in OR in funzione del cui valore vengono estratti solo gli allegati di una data entita' oppure di tutte
     * @return <code>Vector&lt;FileDocBean&gt;</code> - Vector di fileset (riferimenti) agli allegati caricati
     * @throws WebStorageException se si verifica un problema SQL o in qualche puntamento
     */
    @SuppressWarnings("static-method")
    public Vector<FileDocBean> getFileDoc(String nomeEntita, 
                                          String nomeAttributo,
                                          int idBelongs,
                                          int getAll)
                                   throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        FileDocBean fileDoc = null;
        Vector<FileDocBean> vD = new Vector<>();
        String query =
                "SELECT  " +  nomeEntita + "_" + nomeAttributo + ".*," +
                "   data_ultima_modifica AS \"data\"" +
                "  FROM "   + nomeEntita + "_" + nomeAttributo + 
                " WHERE id_" + nomeEntita   + " = ? OR -1 = ? " +
                " ORDER BY data_ultima_modifica, ora_ultima_modifica";
        try {
            con = rol_manager.getConnection();
            try {
                pst = con.prepareStatement(query);
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nel puntamento alla connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            }
            pst = con.prepareStatement(query);
            pst.clearParameters();
            pst.setInt(1, idBelongs);
            pst.setInt(2, getAll);
            rs = pst.executeQuery();
            while (rs.next()) {
                fileDoc = new FileDocBean();
                BeanUtil.populate(fileDoc, rs);
                vD.add(fileDoc);
            }
            return vD;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Problema nella query dei fileset.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                if ( con != null ) con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());                
            } catch (SQLException sqle) {
                throw new WebStorageException(sqle.getMessage());
            }
        }
    }


    /**
     * <p>Restituisce il primo valore trovato data una query 
     * passata come parametro</p>
     *
     * @param query da eseguire
     * @return <code>String</code> - stringa restituita
     * @throws WebStorageException se si verifica un problema nella query o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public String get(String query)
               throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        String value = null;
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(query);
            pst.clearParameters();
            rs = pst.executeQuery();
            if (rs.next()) {
                value = rs.getString(1);
            }
            return value;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Impossibile recuperare un valore.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Restituisce un CodeBean contenente la password criptata e il seme
     * per poter verificare le credenziali inserite dall'utente.</p>
     *
     * @param username   username della persona che ha richiesto il login
     * @return <code>CodeBean</code> - CodeBean contenente la password criptata e il seme
     * @throws WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     */
    @SuppressWarnings({ "null", "static-method" })
    public CodeBean getEncryptedPassword(String username)
                                  throws WebStorageException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs = null;
        CodeBean password = null;
        int nextInt = 0;
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(GET_ENCRYPTEDPASSWORD);
            pst.clearParameters();
            pst.setString(++nextInt, username);
            rs = pst.executeQuery();
            if (rs.next()) {
                password = new CodeBean();
                BeanUtil.populate(password, rs);
            }
            return password;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto PersonBean non valorizzato; problema nella query dell\'utente.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Restituisce un PersonBean rappresentante un utente loggato.</p>
     *
     * @param username  username della persona che ha eseguito il login
     * @param password  password della persona che ha eseguito il login
     * @return <code>PersonBean</code> - PersonBean rappresentante l'utente loggato
     * @throws it.rol.exception.WebStorageException se si verifica un problema nell'esecuzione della query, nell'accesso al db o in qualche tipo di puntamento
     * @throws it.rol.exception.AttributoNonValorizzatoException  eccezione che viene sollevata se questo oggetto viene usato e l'id della persona non &egrave; stato valorizzato (&egrave; un dato obbligatorio)
     */
    @SuppressWarnings({ "null", "static-method" })
    public PersonBean getUser(String username,
                              String password)
                       throws WebStorageException, AttributoNonValorizzatoException {
        Connection con = null;
        PreparedStatement pst = null;
        ResultSet rs, rs1 = null;
        PersonBean usr = null;
        int nextInt = 0;
        Vector<CodeBean> vRuoli = new Vector<>();
        try {
            con = rol_manager.getConnection();
            pst = con.prepareStatement(GET_USR);
            pst.clearParameters();
            pst.setString(++nextInt, username);
            pst.setString(++nextInt, password);
            pst.setString(++nextInt, password);
            rs = pst.executeQuery();
            if (rs.next()) {
                usr = new PersonBean();
                BeanUtil.populate(usr, rs);
                // Se ha trovato l'utente, ne cerca il ruolo
                pst = null;
                pst = con.prepareStatement(GET_RUOLOUTENTE);
                pst.clearParameters();
                pst.setString(1, username);
                rs1 = pst.executeQuery();
                while(rs1.next()) {
                    CodeBean ruolo = new CodeBean();
                    BeanUtil.populate(ruolo, rs1);
                    vRuoli.add(ruolo);
                }
                usr.setRuoli(vRuoli);
            }
            // Just tries to engage the Garbage Collector
            pst = null;
            // Get Out
            return usr;
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Oggetto PersonBean non valorizzato; problema nella query dell\'utente.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (ClassCastException cce) {
            String msg = FOR_NAME + "Problema in una conversione di tipi nella query dell\'utente.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + cce.getMessage(), cce);
        } finally {
            try {
                con.close();
            } catch (NullPointerException npe) {
                String msg = FOR_NAME + "Ooops... problema nella chiusura della connessione.\n";
                LOG.severe(msg);
                throw new WebStorageException(msg + npe.getMessage());
            } catch (SQLException sqle) {
                throw new WebStorageException(FOR_NAME + sqle.getMessage());
            }
        }
    }


    /**
     * <p>Verifica se per l'utente loggato esiste una tupla che indica
     * un precedente login.
     * <ul>
     * <li>Se non esiste una tupla per l'utente loggato, la inserisce.</li>
     * <li>Se esiste una tupla per l'utente loggato, la aggiorna.</li>
     * </ul>
     * In questo modo, il metodo gestisce nella tabella degli accessi
     * sempre l'ultimo accesso e non quelli precedenti.</p>
     *
     * @param username      login dell'utente (username usato per accedere)
     * @throws WebStorageException se si verifica un problema SQL o in qualche tipo di puntamento
     */
    public void manageAccess(String username)
                      throws WebStorageException {
        // TRY-WITH-RESOURCES: Apre e chiude AUTOMATICAMENTE connessione e primo Statement di lettura
        try (Connection con = rol_manager.getConnection();
             PreparedStatement pstSelect = con.prepareStatement(GET_ACCESSLOG_BY_LOGIN)) {
            int nextParam = NOTHING;
            pstSelect.clearParameters();
            pstSelect.setString(++nextParam, username);
            // TRY-WITH-RESOURCES: Chiude AUTOMATICAMENTE anche il ResultSet
            try (ResultSet rs = pstSelect.executeQuery()) {
                // BEGIN: ==> Avvia la transazione prima di leggere/scrivere
                con.setAutoCommit(false);
                if (rs.next()) {    // Esiste già un accesso: LO AGGIORNA
                    CodeBean accessRow = new CodeBean();
                    BeanUtil.populate(accessRow, rs);
                    try (PreparedStatement pstUpdate = con.prepareStatement(UPDATE_ACCESSLOG_BY_USER)) {
                        pstUpdate.clearParameters();
                        // Nota: qui nextParam vale già 1 (come nel codice originale)
                        pstUpdate.setString(nextParam, username);
                        /* === Campi automatici   === */ 
                        // Non accetta un GregorianCalendar né una data java.util.Date, ma java.sql.Date
                        pstUpdate.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate())));
                        // Non accetta una Stringa, ma un oggetto java.sql.Time
                        pstUpdate.setTime(++nextParam, Utils.getCurrentTime());
                        pstUpdate.setInt(++nextParam, accessRow.getId());
                        pstUpdate.executeUpdate();
                    } catch (AttributoNonValorizzatoException anve) {
                        String msg = FOR_NAME + "Probabile problema nel recupero dell'id dell\'ultimo accesso\n";
                        LOG.severe(msg);
                        throw new WebStorageException(msg + anve.getMessage(), anve);
                    }
                } else {            // Non esiste un accesso: NE CREA 1 NUOVO
                    try (PreparedStatement pstInsert = con.prepareStatement(INSERT_ACCESSLOG_BY_USER)) {
                        pstInsert.clearParameters();
                        int nextVal = getMax("access_log") + ELEMENT_LEV_1;
                        // Nota: qui nextParam vale già 1
                        pstInsert.setInt(nextParam, nextVal);
                        pstInsert.setString(++nextParam, username);
                        pstInsert.setDate(++nextParam, Utils.convert(Utils.convert(Utils.getCurrentDate())));
                        pstInsert.setTime(++nextParam, Utils.getCurrentTime());
                        pstInsert.executeUpdate();
                    }
                }
                // END: <== Se tutto va bene, effettua il commit
                con.commit();
            } catch (Exception e) {
                // In caso di QUALSIASI errore all'interno della transazione, esegue il rollback
                try {
                    LOG.warning(FOR_NAME + "Si e' verificata un'eccezione nel metodo manageAccess. Tento il rollback!");
                    con.rollback();
                } catch (SQLException ex) {
                    LOG.warning(FOR_NAME + "Impossibile eseguire il rollback della transazione: " + ex.getMessage());
                }
                // Smista subito l'eccezione nel tipo corretto senza rilanciare 'e' generico
                if (e instanceof AttributoNonValorizzatoException) {
                    String msg = FOR_NAME + "Probabile problema nel recupero dell'id dell'ultimo accesso\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else if (e instanceof SQLException || e instanceof NumberFormatException || e instanceof NullPointerException) {
                    String msg = FOR_NAME + "Tupla non aggiornata correttamente; problema nella query che inserisce o in quella che aggiorna ultimo accesso al sistema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                } else {
                    String msg = FOR_NAME + "Si e' verificato un problema.\n" + e.getMessage();
                    LOG.severe(msg);
                    throw new WebStorageException(msg, e);
                }
            }
            // Logging
            String msg = "Si e' loggato l'utente: " + username +
                         " in data:" + Utils.format(Utils.getCurrentDate()) +
                         " alle ore:" + Utils.getCurrentTime() +
                         ".\n";
            LOG.info(msg);
        } catch (WebStorageException wse) {
            throw wse;    
        } catch (SQLException sqle) {
            String msg = FOR_NAME + "Tupla non aggiornata correttamente; problema nella query che inserisce o in quella che aggiorna ultimo accesso al sistema.\n";
            LOG.severe(msg);
            throw new WebStorageException(msg + sqle.getMessage(), sqle);
        } catch (Exception e) {
            String msg = FOR_NAME + "Si e' verificato un problema.\n" + e.getMessage();
            LOG.severe(msg);
            throw new WebStorageException(msg, e);
        }
    }

}
