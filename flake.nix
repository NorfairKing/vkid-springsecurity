{
  description = "VK ID Spring Security library";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-25.11";
  };

  outputs = { self, nixpkgs }:
    let
      system = "x86_64-linux";
      pkgs = nixpkgs.legacyPackages.${system};
      jdk = pkgs.jdk11;
    in
    {
      packages.${system}.default = pkgs.maven.buildMavenPackage {
        pname = "vkid-spring-security";
        version = "1.6-SNAPSHOT";
        src = self;

        mvnJdk = jdk;
        mvnParameters = "-DskipTests";
        mvnHash = "sha256-olHOex6qpBqc2+QdODZUCpVqotAhUtdXarAnuHe0c7w=";

        installPhase = ''
          mkdir -p $out/share/java
          cp target/*.jar $out/share/java/
        '';
      };

      devShells.${system}.default = pkgs.mkShell {
        buildInputs = [
          jdk
          pkgs.maven
        ];
      };

      checks.${system} = {
        package = self.packages.${system}.default;
        devShell = self.devShells.${system}.default;
      };
    };
}
