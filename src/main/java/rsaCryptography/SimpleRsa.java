package rsaCryptography;

import java.math.BigInteger;

public class SimpleRsa {

    static final long MAX_SAFE_MODULUS = 3037000499L;

    private long n;
    private long e;
    private long d;
    private long phi;


    public void generateKeys(long p, long q, long publicExponent){

        if(p == q || !isPrime(p) || !isPrime(q)){
            throw new IllegalArgumentException("p and q must be different prime numbers");
        }

        long modulus;
        long phiValue;

        try{
            modulus = Math.multiplyExact(p,q);

            phiValue = Math.multiplyExact(p - 1, q - 1);
        } catch(ArithmeticException exception){
            throw new IllegalArgumentException("p and q are too large");
        }

        if(modulus > MAX_SAFE_MODULUS){
            throw new IllegalArgumentException("n is too large");
        }

        if(publicExponent <= 1 || publicExponent >= phiValue){
            throw new IllegalArgumentException("e must be between 1 and phi");
        }

        if(gcd(publicExponent, phiValue) != 1){
            throw new IllegalArgumentException("gcd(e,phi) must be 1");
        }

        long privateExponent = modInverse(publicExponent, phiValue);

        n = modulus;
        phi = phiValue;
        e = publicExponent;
        d = privateExponent;
    }

    private boolean isPrime(long value){

        if(value < 2){
            return false;
        }
        return BigInteger.valueOf(value).isProbablePrime(40);
    }

    private long gcd(long a, long b){

        while(b != 0){
            long remainder = a % b;

            a = b;
            b = remainder;
        }
        return a;
    }

    private long modInverse(long value, long modulus){

        return BigInteger.valueOf(value)
                .modInverse(BigInteger.valueOf(modulus))
                .longValueExact();
    }

    public static long modPow(long base, long exponent, long modulus){

        if(base < 0 || exponent < 0){
            throw new IllegalArgumentException("Negative input is not allowed");
        }

        if(modulus < 1 || modulus > MAX_SAFE_MODULUS){
            throw new IllegalArgumentException("Modulus is outside the safe range");
        }

        long result = 1 % modulus;
        base = base % modulus;

        while(exponent > 0){

            if(exponent % 2 == 1){
                result = (result * base) % modulus;
            }

            base = (base * base) % modulus;

            exponent = exponent / 2;
        }
        return result;
    }

    public long encrypt(long message){

        validateInput(message);

        return modPow(message, e, n);
    }

    public long decrypt(long cipher){

        validateInput(cipher);

        return modPow(cipher, d, n);
    }

    private void validateInput(long value){

        if(n == 0){
            throw new IllegalStateException("Generate keys first");
        }

        if(value < 0 || value >= n){
            throw new IllegalArgumentException("The value must be in [0, n]");
        }
    }

    public long getN(){
        return n;
    }

    public long getE(){
        return e;
    }

    public long getD(){
        return d;
    }

    public long getPhi(){
        return phi;
    }
}
