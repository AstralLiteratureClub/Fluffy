package bet.astral.fluffy;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;
import org.jetbrains.annotations.NotNull;

public class FluffyLoader implements PluginLoader {

	public static final RemoteRepository MAVEN_CENTRAL_REPOSITORY = new RemoteRepository.Builder(
			"central",
			"default",
			MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR
	).build();
	public static final RemoteRepository PAPER_REPOSITORY = new RemoteRepository.Builder(
			"papermc",
			"default",
			"https://repo.papermc.io/repository/maven-public/"
	).build();
	public static final RemoteRepository JITPACK_REPOSITORY = new RemoteRepository.Builder(
			"jitpack",
			"default",
			"https://jitpack.io"
	).build();

	@Override
	public void classloader(@NotNull PluginClasspathBuilder pluginClasspathBuilder) {
		MavenLibraryResolver resolver = new MavenLibraryResolver();

		resolver.addRepository(MAVEN_CENTRAL_REPOSITORY);
		resolver.addRepository(PAPER_REPOSITORY);
		resolver.addRepository(JITPACK_REPOSITORY);

		for (String dependency : FluffyDependencies.LIBRARIES) {
			resolver.addDependency(new Dependency(new DefaultArtifact(dependency), null));
		}
		pluginClasspathBuilder.addLibrary(resolver);
	}
}
