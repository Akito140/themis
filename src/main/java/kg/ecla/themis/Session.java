package kg.ecla.themis;

import kg.ecla.themis.db.CaseDao;
import kg.ecla.themis.db.ClientDao;
import kg.ecla.themis.db.Database;
import kg.ecla.themis.db.HearingDao;
import kg.ecla.themis.security.Crypto;

/** Everything that exists only while the user is logged in: the key and the DAOs that use it. */
public class Session {
    private final Crypto crypto;
    private final ClientDao clients;
    private final CaseDao cases;
    private final HearingDao hearings;

    public Session(Database database, Crypto crypto) {
        this.crypto = crypto;
        this.clients = new ClientDao(database, crypto);
        this.cases = new CaseDao(database, crypto);
        this.hearings = new HearingDao(database, crypto);
    }

    public ClientDao clients() {
        return clients;
    }

    public CaseDao cases() {
        return cases;
    }

    public HearingDao hearings() {
        return hearings;
    }

    /** Logout: the key is dropped, so these DAOs cannot decrypt anything any more. */
    public void close() {
        crypto.clear();
    }
}
