package bet.astral.fluffy.database;

import bet.astral.fluffy.FluffyCombat;
import lombok.Getter;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Function;

@Getter
public abstract class Connect {
    private final FluffyCombat fluffy;
    private final Connection connection;

    public Connect(FluffyCombat fluffyCombat) {
        this.fluffy = fluffyCombat;
        this.connection = connect();
    }
    public abstract Connection connect();
    public void onEnable(){ }
    public synchronized void onDisable(){
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                getFluffy().getComponentLogger().error("Failed to close database connection", e);
            }
        }
    }

    public boolean isClosed() throws SQLException {
        return getConnection().isClosed();
    }

    public <T> Function<Throwable, T> exception(String name){
        return throwable -> {
            getFluffy().getComponentLogger()
                    .error(name, throwable);
            return null;
        };
    }
}
