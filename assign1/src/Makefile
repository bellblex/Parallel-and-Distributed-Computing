# Compiler
CXX = g++

# Compiler flags
CXXFLAGS = -std=c++11 -Wall -O2

# Target executable name
TARGET = MatrixProduct

# Source files
# Source files
SRC = MatrixProduct.cpp

# Object files (same as the source files, but with .o extension)
# Object files 
OBJ = $(SRC:.cpp=.o)

# Default target
all: $(TARGET)


# Rule to link the object files and create the executable
$(TARGET): $(OBJ)
	$(CXX) $(CXXFLAGS) $(OBJ) -o $(TARGET)

# Rule to compile the source files into object files
%.o: %.cpp
	$(CXX) $(CXXFLAGS) -c $< -o $@

# Clean rule to remove object and executable files
clean:
	rm -f $(OBJ) $(TARGET)

# Run the compiled program
run: $(TARGET)
run: $(TARGET)
	./$(TARGET)

# PHONY targets (these don't create files)
# PHONY targets 
.PHONY: all clean run
