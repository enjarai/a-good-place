plugins {
    id("com.possible-triangle.common")
}

common {
    neoformVersion = "26.4-1"
    accessWidener()
}

dependencies {

    modCompileOnly("curse.maven:sodium-394468:10150780")

}