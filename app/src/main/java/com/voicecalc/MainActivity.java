BigDecimal power() {
            BigDecimal v = atom();
            if (take('^')) {
                int n = power().intValueExact();
                if (n < 0 || n > 1000)
                    throw new IllegalArgumentException();
                v = v.pow(n, mc);
            }
            return v;
        }

        BigDecimal atom() {
            if (take('−')) return atom().negate();
            if (take('+')) return atom();

            if (take('(')) {
                BigDecimal v = sum();
                if (!take(')')) throw new IllegalArgumentException();
                return v;
            }

            int start = i;
            while (Character.isDigit(peek()) || peek() == '.') i++;

            if (start == i) throw new IllegalArgumentException();

            return new BigDecimal(s.substring(start, i));
        }
    }
}
