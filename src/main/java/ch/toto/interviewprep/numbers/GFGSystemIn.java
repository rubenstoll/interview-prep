package ch.toto.interviewprep.numbers;

import java.util.Scanner;

// Driver Class
class GFGSystemIn {
    // Main Function
    static void main(String[] ignoredArgs)
    {
        // Scanner class with System.in
        Scanner sc = new Scanner(System.in);
        // Taking input from the user
        System.out.println("Enter number");
        int x = sc.nextInt();
        System.out.println("Enter second number");
        int y = sc.nextInt();
        // Printing the output
        System.out.printf("Addition: %d", x + y);
    }
}